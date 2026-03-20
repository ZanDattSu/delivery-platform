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

@Component
public class OrderMetrics {

    private final MeterRegistry meterRegistry;

    private final Counter ordersCreatedCounter;
    private final Counter ordersPaidCounter;
    private final Counter ordersCancelledCounter;
    private final Counter ordersPaymentFailedCounter;
    private final Counter ordersDeliveryAssignedCounter;
    private final Counter paymentServiceErrorsCounter;
    private final Counter deliveryEventsProcessedCounter;
    private final Counter deliveryEventsFailedCounter;

    private final DistributionSummary orderAmountSummary;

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
                .tag("operation", "create-payment")
                .register(meterRegistry);
        this.deliveryEventsProcessedCounter = Counter.builder("kafka_messages_processed_total")
                .description("Total number of processed Kafka messages")
                .tag("topic", "delivery.events")
                .register(meterRegistry);
        this.deliveryEventsFailedCounter = Counter.builder("kafka_processing_errors_total")
                .description("Total number of Kafka message processing errors")
                .tag("topic", "delivery.events")
                .register(meterRegistry);
        this.orderAmountSummary = DistributionSummary.builder("orders_amount")
                .description("Distribution of order total amounts")
                .baseUnit("rub")
                .register(meterRegistry);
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
                .tag("result", result)
                .register(meterRegistry)
                .record(duration);
    }

    public void recordExternalPaymentCallDuration(Duration duration, String result) {
        Timer.builder("external_call_duration_seconds")
                .description("External payment service call duration")
                .tag("client", "payment-service")
                .tag("operation", "create-payment")
                .tag("result", result)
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
}
