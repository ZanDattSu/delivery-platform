package dev.zandattsu.orderservice.service;

import dev.zandattsu.orderservice.domain.OrderItemJpaRepository;
import dev.zandattsu.orderservice.domain.OrderJpaRepository;
import dev.zandattsu.orderservice.entity.Order;
import dev.zandattsu.orderservice.entity.OrderItem;
import dev.zandattsu.orderservice.exception.*;
import dev.zandattsu.orderservice.external.PaymentHttpClient;
import dev.zandattsu.platform.http.order.OrderStatus;
import dev.zandattsu.platform.http.payment.CreatePaymentRequestDto;
import dev.zandattsu.platform.http.payment.CreatePaymentResponseDto;
import dev.zandattsu.platform.http.payment.PaymentMethod;
import dev.zandattsu.platform.http.payment.PaymentStatus;
import dev.zandattsu.platform.kafka.DeliveryAssignedEvent;
import dev.zandattsu.platform.kafka.OrderPaidEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@RequiredArgsConstructor
@Service
public class OrderService {

    private final OrderJpaRepository orderRepository;

    private final OrderItemJpaRepository orderItemRepository;
    private final PaymentHttpClient paymentHttpClient;
    private final KafkaTemplate<UUID, OrderPaidEvent> kafkaTemplate;

    @Value("${order-paid-topic}")
    private String orderPaidTopic;

    public Order getOrderById(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }

    public OrderItem getOrderItemById(UUID id) {
        var orderItemOptional = orderItemRepository.findById(id);
        return orderItemOptional.orElseThrow(() -> new OrderItemNotFoundException(id));
    }

    public Order create(Order order) {
        order.setOrderStatus(OrderStatus.PENDING_PAYMENT);

        var totalAmount = calculateOrderPrice(order);
        order.setTotalAmount(totalAmount);

        return orderRepository.save(order);
    }

    private BigDecimal calculateOrderPrice(Order order) {
        BigDecimal totalPrice = BigDecimal.ZERO;
        for (OrderItem item : order.getItems()) {
            var randomPrice = BigDecimal.valueOf(
                    ThreadLocalRandom.current().nextLong(10000, 500000)
            ).movePointLeft(2);

            item.setPriceAtPurchase(randomPrice);

            totalPrice = item.getPriceAtPurchase()
                    .multiply(BigDecimal.valueOf(item.getQuantity()))
                    .add(totalPrice);
        }
        return totalPrice;
    }

    public Order processPayment(
            UUID id,
            PaymentMethod paymentMethod
    ) {
        var order = getOrderById(id);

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

        return orderRepository.save(order);
    }

    private CreatePaymentResponseDto paymentClientCreatePayment(UUID id, PaymentMethod paymentMethod, Order order) {
        CreatePaymentResponseDto response;
        try {
            response = paymentHttpClient.createPayment(CreatePaymentRequestDto.builder()
                    .orderId(id)
                    .paymentMethod(paymentMethod)
                    .amount(order.getTotalAmount())
                    .build());
        } catch (RestClientResponseException ex) {
            log.error("Payment service responded with error: status={}, orderId={}", ex.getStatusCode(), id, ex);
            throw PaymentServiceException.upstreamError(id, ex.getStatusCode(), ex);
        } catch (RestClientException ex) {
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

    public void processDeliveryAssigned(DeliveryAssignedEvent event) {
        var order = getOrderById(event.orderId());

        if (order.getOrderStatus() == OrderStatus.DELIVERY_ASSIGNED) {
            log.info("Delivery already assigned for orderId={}, duplicate event ignored", order.getId());
            return;
        }

        if (order.getOrderStatus() != OrderStatus.PAID) {
            processIncorrectDeliveryState(order);
        }

        order.setOrderStatus(OrderStatus.DELIVERY_ASSIGNED);
        order.setCourierName(event.courierName());
        order.setEtaMinutes(event.etaMinutes());

        orderRepository.save(order);
        log.info("Order delivery assigned processed: orderId={}", order.getId());
    }

    private void processIncorrectDeliveryState(Order order) {
        if (order.getOrderStatus() == OrderStatus.DELIVERY_ASSIGNED) {
            log.info("Order delivery already processed: orderId={}", order.getId());
        } else {
            log.error("Trying to assign delivery but order have incorrect state: state={}", order.getOrderStatus());
            throw new InvalidOrderStateException(order.getId(), OrderStatus.PAID, order.getOrderStatus());
        }
    }

    @Transactional
    public Order cancelOrder(UUID id, String reason) {
        var order = getOrderById(id);

        if (order.getOrderStatus() == OrderStatus.CANCELLED) {
            log.info("Order already cancelled: orderId={}", id);
            throw new OrderAlreadyCancelledException(id);
        }

        if (!canBeCancelled(order.getOrderStatus())) {
            throw new OrderCancellationNotAllowedException(id, order.getOrderStatus());
        }

        applyCancellation(order, reason);

        return orderRepository.save(order);
    }

    private boolean canBeCancelled(OrderStatus status) {
        return status == OrderStatus.PENDING_PAYMENT
                || status == OrderStatus.PAID
                || status == OrderStatus.PAYMENT_FAILED;
    }

    private void applyCancellation(Order order, String reason) {
        order.setOrderStatus(OrderStatus.CANCELLED);
        order.setCancelReason(reason);
        order.setCancelledAt(OffsetDateTime.now());
    }
}
