package dev.zandattsu.orderservice.service;

import dev.zandattsu.orderservice.domain.OrderJpaRepository;
import dev.zandattsu.orderservice.entity.Order;
import dev.zandattsu.orderservice.entity.OrderItem;
import dev.zandattsu.orderservice.exception.OrderAlreadyCancelledException;
import dev.zandattsu.orderservice.exception.OrderCancellationNotAllowedException;
import dev.zandattsu.platform.http.order.OrderStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@RequiredArgsConstructor
@Service
public class OrderService {

    private final OrderJpaRepository orderRepository;
    private final OrderQueryService orderQueryService;
    private final CachedOrderFacade cachedOrderFacade;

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

    @Transactional
    public Order cancelOrder(UUID id, String reason) {
        var order = orderQueryService.getOrderById(id);

        if (order.getOrderStatus() == OrderStatus.CANCELLED) {
            log.info("Order already cancelled: orderId={}", id);
            throw new OrderAlreadyCancelledException(id);
        }

        if (!canBeCancelled(order.getOrderStatus())) {
            throw new OrderCancellationNotAllowedException(id, order.getOrderStatus());
        }

        applyCancellation(order, reason);

        var savedOrder = orderRepository.save(order);
        cachedOrderFacade.putOrder(savedOrder);
        return savedOrder;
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
