package dev.zandattsu.orderservice.service;

import dev.zandattsu.orderservice.entity.Order;
import dev.zandattsu.platform.http.order.OrderStatus;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class OrderMetrics {

    private static final String OPERATION = "operation";
    private static final String RESULT = "result";
    private static final String ERROR = "error";
    private static final String ORDERS = "orders";
    private static final String CACHE = "cache";

    private final MeterRegistry meterRegistry;

    private final Counter ordersCreatedCounter;
    private final Counter ordersPaidCounter;
    private final Counter ordersCancelledCounter;
    private final Counter ordersPaymentFailedCounter;
    private final Counter ordersDeliveryAssignedCounter;
    private final Counter paymentServiceErrorsCounter;
    private final Counter deliveryEventsProcessedCounter;
    private final Counter deliveryEventsFailedCounter;
    private final Counter dbReadsCounter;
    private final Counter dbWritesCounter;
    private final Counter dbErrorsCounter;
    private final Counter cacheReadsCounter;
    private final Counter cacheWritesCounter;
    private final Counter cacheHitsCounter;
    private final Counter cacheMissesCounter;
    private final Counter cacheErrorsCounter;

    private final DistributionSummary orderAmountSummary;
    private final AtomicInteger dbInFlightOperations = new AtomicInteger();
    private final AtomicInteger cacheInFlightOperations = new AtomicInteger();

    public OrderMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.ordersCreatedCounter = Counter.builder("orders_created_total")
                .description("Total number of created orders")
                .tag("source", "api")
                .register(meterRegistry);
        this.ordersPaidCounter = Counter.builder("orders_paid_total")
                .description("Total number of paid orders")
                .register(meterRegistry);
        this.ordersCancelledCounter = Counter.builder("orders_cancelled_total")
                .description("Total number of cancelled orders")
                .register(meterRegistry);
        this.ordersPaymentFailedCounter = Counter.builder("orders_payment_failed_total")
                .description("Total number of orders with failed payment")
                .register(meterRegistry);
        this.ordersDeliveryAssignedCounter = Counter.builder("orders_delivery_assigned_total")
                .description("Total number of orders with assigned delivery")
                .register(meterRegistry);
        this.paymentServiceErrorsCounter = Counter.builder("external_call_errors_total")
                .description("Total number of failed external service calls")
                .tag("client", "payment-service")
                .tag(OPERATION, "create-payment")
                .register(meterRegistry);
        this.deliveryEventsProcessedCounter = Counter.builder("kafka_messages_processed_total")
                .description("Total number of processed Kafka messages")
                .tag("topic", "delivery.events")
                .register(meterRegistry);
        this.deliveryEventsFailedCounter = Counter.builder("kafka_processing_errors_total")
                .description("Total number of Kafka message processing errors")
                .tag("topic", "delivery.events")
                .register(meterRegistry);
        this.dbReadsCounter = Counter.builder("db_reads_total")
                .description("Total number of DB read operations")
                .register(meterRegistry);
        this.dbWritesCounter = Counter.builder("db_writes_total")
                .description("Total number of DB write operations")
                .register(meterRegistry);
        this.dbErrorsCounter = Counter.builder("db_errors_total")
                .description("Total number of DB operation errors")
                .register(meterRegistry);
        this.cacheReadsCounter = Counter.builder("cache_reads_total")
                .description("Total number of cache read operations")
                .tag(CACHE, ORDERS)
                .register(meterRegistry);
        this.cacheWritesCounter = Counter.builder("cache_writes_total")
                .description("Total number of cache write operations")
                .tag(CACHE, ORDERS)
                .register(meterRegistry);
        this.cacheHitsCounter = Counter.builder("cache_hits_total")
                .description("Total number of cache hits")
                .tag(CACHE, ORDERS)
                .register(meterRegistry);
        this.cacheMissesCounter = Counter.builder("cache_misses_total")
                .description("Total number of cache misses")
                .tag(CACHE, ORDERS)
                .register(meterRegistry);
        this.cacheErrorsCounter = Counter.builder("cache_errors_total")
                .description("Total number of cache operation errors")
                .tag(CACHE, ORDERS)
                .register(meterRegistry);
        this.orderAmountSummary = DistributionSummary.builder("orders_amount")
                .description("Distribution of order total amounts")
                .baseUnit("rub")
                .register(meterRegistry);
        meterRegistry.gauge("db_in_flight_operations", dbInFlightOperations);
        meterRegistry.gauge("cache_in_flight_operations", cacheInFlightOperations);
    }

    public void recordOrderCreated(Order order) {
        ordersCreatedCounter.increment();
        if (order.getTotalAmount() != null) {
            orderAmountSummary.record(order.getTotalAmount().doubleValue());
        }
    }

    public void recordOrderCancelled(Order order, OrderStatus previousStatus) {
        ordersCancelledCounter.increment();
        recordOrderTransition(previousStatus, OrderStatus.CANCELLED);
        recordTimeToState(order, OrderStatus.CANCELLED);
    }

    public void recordOrderPaid(Order order, OrderStatus previousStatus) {
        ordersPaidCounter.increment();
        recordOrderTransition(previousStatus, OrderStatus.PAID);
        recordTimeToState(order, OrderStatus.PAID);
    }

    public void recordPaymentFailed(Order order, OrderStatus previousStatus) {
        ordersPaymentFailedCounter.increment();
        recordOrderTransition(previousStatus, OrderStatus.PAYMENT_FAILED);
        recordTimeToState(order, OrderStatus.PAYMENT_FAILED);
    }

    public void recordDeliveryAssigned(Order order, OrderStatus previousStatus) {
        ordersDeliveryAssignedCounter.increment();
        recordOrderTransition(previousStatus, OrderStatus.DELIVERY_ASSIGNED);
        recordTimeToState(order, OrderStatus.DELIVERY_ASSIGNED);
        recordAssignmentDuration(order);
    }

    public void recordPaymentProcessingDuration(Duration duration, String result) {
        Timer.builder("payment_processing_duration_seconds")
                .description("Order payment processing duration")
                .tag(RESULT, result)
                .register(meterRegistry)
                .record(duration);
    }

    public void recordExternalPaymentCallDuration(Duration duration, String result) {
        Timer.builder("external_call_duration_seconds")
                .description("External payment service call duration")
                .tag("client", "payment-service")
                .tag(OPERATION, "create-payment")
                .tag(RESULT, result)
                .register(meterRegistry)
                .record(duration);
    }

    public void recordExternalPaymentCallError() {
        paymentServiceErrorsCounter.increment();
    }

    public void recordDeliveryEventProcessed() {
        deliveryEventsProcessedCounter.increment();
    }

    public void recordDeliveryEventFailed() {
        deliveryEventsFailedCounter.increment();
    }

    public void recordDbOperationStart(boolean write) {
        if (write) {
            dbWritesCounter.increment();
        } else {
            dbReadsCounter.increment();
        }
        dbInFlightOperations.incrementAndGet();
    }

    public void recordDbOperationSuccess(String operation, boolean write, Duration duration) {
        recordDbOperationDuration(operation, write, "success", duration);
        dbInFlightOperations.decrementAndGet();
    }

    public void recordDbOperationError(String operation, boolean write, Duration duration) {
        dbErrorsCounter.increment();
        recordDbOperationDuration(operation, write, ERROR, duration);
        dbInFlightOperations.decrementAndGet();
    }

    public void recordCacheReadStarted() {
        cacheReadsCounter.increment();
        cacheInFlightOperations.incrementAndGet();
    }

    public void recordCacheReadHit(Duration duration) {
        cacheHitsCounter.increment();
        recordCacheReadDuration("hit", duration);
        cacheInFlightOperations.decrementAndGet();
    }

    public void recordCacheReadMiss(Duration duration) {
        cacheMissesCounter.increment();
        recordCacheReadDuration("miss", duration);
        cacheInFlightOperations.decrementAndGet();
    }

    public void recordCacheReadError(Duration duration) {
        cacheErrorsCounter.increment();
        recordCacheReadDuration(ERROR, duration);
        cacheInFlightOperations.decrementAndGet();
    }

    public void recordCacheWriteStarted() {
        cacheWritesCounter.increment();
        cacheInFlightOperations.incrementAndGet();
    }

    public void recordCacheWriteSuccess(Duration duration) {
        Timer.builder("cache_write_duration_seconds")
                .description("Cache write operation duration")
                .tag(CACHE, ORDERS)
                .tag(RESULT, "success")
                .register(meterRegistry)
                .record(duration);
        cacheInFlightOperations.decrementAndGet();
    }

    public void recordCacheWriteError(Duration duration) {
        cacheErrorsCounter.increment();
        Timer.builder("cache_write_duration_seconds")
                .description("Cache write operation duration")
                .tag(CACHE, ORDERS)
                .tag(RESULT, ERROR)
                .register(meterRegistry)
                .record(duration);
        cacheInFlightOperations.decrementAndGet();
    }

    private void recordOrderTransition(OrderStatus from, OrderStatus to) {
        if (from == null || to == null || from == to) {
            return;
        }

        Counter.builder("order_state_transitions_total")
                .description("Total number of order status transitions")
                .tag("from", from.name())
                .tag("to", to.name())
                .register(meterRegistry)
                .increment();
    }

    private void recordTimeToState(Order order, OrderStatus state) {
        OffsetDateTime createdAt = order.getCreatedAt();
        if (createdAt == null) {
            return;
        }

        Duration duration = Duration.between(createdAt, OffsetDateTime.now());
        if (!duration.isNegative()) {
            Timer.builder("order_time_to_state_duration_seconds")
                    .description("Time from order creation to specific state")
                    .tag("state", state.name())
                    .register(meterRegistry)
                    .record(duration);
        }
    }

    private void recordAssignmentDuration(Order order) {
        OffsetDateTime createdAt = order.getCreatedAt();
        if (createdAt == null) {
            return;
        }

        Duration duration = Duration.between(createdAt, OffsetDateTime.now());
        if (!duration.isNegative()) {
            Timer.builder("delivery_assignment_duration_seconds")
                    .description("Time from order creation to delivery assignment")
                    .register(meterRegistry)
                    .record(duration);
        }
    }

    private void recordDbOperationDuration(
            String operation,
            boolean write,
            String result,
            Duration duration
    ) {
        Timer.builder("db_operation_duration_seconds")
                .description("DB operation duration")
                .tag(OPERATION, operation)
                .tag("type", write ? "write" : "read")
                .tag(RESULT, result)
                .register(meterRegistry)
                .record(duration);
    }

    private void recordCacheReadDuration(String result, Duration duration) {
        Timer.builder("cache_read_duration_seconds")
                .description("Cache read operation duration")
                .tag(CACHE, ORDERS)
                .tag(RESULT, result)
                .register(meterRegistry)
                .record(duration);
    }

}
