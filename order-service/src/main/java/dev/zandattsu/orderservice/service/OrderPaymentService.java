package dev.zandattsu.orderservice.service;

import dev.zandattsu.orderservice.domain.OrderJpaRepository;
import dev.zandattsu.orderservice.entity.Order;
import dev.zandattsu.orderservice.exception.InvalidOrderStateException;
import dev.zandattsu.orderservice.exception.PaymentServiceException;
import dev.zandattsu.orderservice.external.PaymentHttpClient;
import dev.zandattsu.platform.http.order.OrderStatus;
import dev.zandattsu.platform.http.payment.CreatePaymentRequestDto;
import dev.zandattsu.platform.http.payment.CreatePaymentResponseDto;
import dev.zandattsu.platform.http.payment.PaymentMethod;
import dev.zandattsu.platform.http.payment.PaymentStatus;
import dev.zandattsu.platform.kafka.OrderPaidEvent;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderPaymentService {

    private final OrderJpaRepository orderRepository;
    private final PaymentHttpClient paymentHttpClient;
    private final KafkaTemplate<UUID, OrderPaidEvent> kafkaTemplate;
    private final OrderQueryService orderQueryService;
    private final CachedOrderFacade cachedOrderFacade;
    private final OrderMetrics orderMetrics;

    @Value("${order-paid-topic}")
    private String orderPaidTopic;

    @Transactional
    public Order processPayment(
            UUID id,
            PaymentMethod paymentMethod
    ) {
        var paymentStartedAt = Instant.now();
        var order = orderQueryService.getOrderById(id);
        var previousStatus = order.getOrderStatus();

        if (order.getOrderStatus() == OrderStatus.PAID) {
            log.info("Order already paid: orderId={}", id);
            return order;
        }

        if (order.getOrderStatus() == OrderStatus.DELIVERY_ASSIGNED
                || order.getOrderStatus() == OrderStatus.DELIVERED) {
            log.info("Order already processed after payment: orderId={}, status={}", id, order.getOrderStatus());
            return order;
        }

        if (order.getOrderStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new InvalidOrderStateException(id, OrderStatus.PENDING_PAYMENT, order.getOrderStatus());
        }

        var response = paymentClientCreatePayment(id, paymentMethod, order);

        var status = response.paymentStatus() == PaymentStatus.PAYMENT_SUCCEEDED
                ? OrderStatus.PAID
                : OrderStatus.PAYMENT_FAILED;

        order.setOrderStatus(status);

        if (status == OrderStatus.PAID) {
            sendOrderPaidEvent(order, response);
        }

        var savedOrder = orderRepository.save(order);
        cachedOrderFacade.putOrder(savedOrder);

        if (status == OrderStatus.PAID) {
            orderMetrics.recordOrderPaid(savedOrder, previousStatus);
        } else {
            orderMetrics.recordPaymentFailed(savedOrder, previousStatus);
        }
        orderMetrics.recordPaymentProcessingDuration(
                Duration.between(paymentStartedAt, Instant.now()),
                status.name()
        );

        return savedOrder;
    }

    private CreatePaymentResponseDto paymentClientCreatePayment(UUID id, PaymentMethod paymentMethod, Order order) {
        var callStartedAt = Instant.now();
        CreatePaymentResponseDto response;
        try {
            response = paymentHttpClient.createPayment(CreatePaymentRequestDto.builder()
                    .orderId(id)
                    .paymentMethod(paymentMethod)
                    .amount(order.getTotalAmount())
                    .build());
            orderMetrics.recordExternalPaymentCallDuration(
                    Duration.between(callStartedAt, Instant.now()),
                    "success"
            );
        } catch (RestClientResponseException ex) {
            orderMetrics.recordExternalPaymentCallDuration(
                    Duration.between(callStartedAt, Instant.now()),
                    "http_error"
            );
            orderMetrics.recordExternalPaymentCallError();
            log.error("Payment service responded with error: status={}, orderId={}", ex.getStatusCode(), id, ex);
            throw PaymentServiceException.upstreamError(id, ex.getStatusCode(), ex);
        } catch (RestClientException ex) {
            orderMetrics.recordExternalPaymentCallDuration(
                    Duration.between(callStartedAt, Instant.now()),
                    "network_error"
            );
            orderMetrics.recordExternalPaymentCallError();
            log.error("Payment service request failed: orderId={}", id, ex);
            throw PaymentServiceException.unavailable(id, ex);
        }
        return response;
    }

    private void sendOrderPaidEvent(
            Order order,
            CreatePaymentResponseDto resp
    ) {
        kafkaTemplate.send(
                orderPaidTopic,
                order.getId(),
                OrderPaidEvent.builder()
                        .orderId(order.getId())
                        .paymentId(resp.paymentId())
                        .amount(order.getTotalAmount())
                        .paymentMethod(resp.paymentMethod())
                        .build()
        ).thenAccept(result ->
                log.info("Order paid event send: id={}", order.getId())
        );
    }
}
