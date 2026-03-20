package dev.zandattsu.orderservice.service;

import dev.zandattsu.orderservice.domain.OrderJpaRepository;
import dev.zandattsu.orderservice.domain.OrderMapper;
import dev.zandattsu.orderservice.entity.Order;
import dev.zandattsu.orderservice.entity.OrderItem;
import dev.zandattsu.orderservice.exception.OrderAlreadyCancelledException;
import dev.zandattsu.orderservice.exception.OrderCancellationNotAllowedException;
import dev.zandattsu.platform.http.order.OrderDto;
import dev.zandattsu.platform.http.order.OrderStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
    private final OrderMetrics orderMetrics;

    private final OrderMapper orderMapper;

    public Order create(Order order) {
        order.setOrderStatus(OrderStatus.PENDING_PAYMENT);

        var totalAmount = calculateOrderPrice(order);
        order.setTotalAmount(totalAmount);

        var savedOrder = orderRepository.save(order);
        orderMetrics.recordOrderCreated(savedOrder);
        return savedOrder;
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
        var previousStatus = order.getOrderStatus();

        if (order.getOrderStatus() == OrderStatus.CANCELLED) {
            log.info("Order already cancelled: orderId={}", id);
            throw new OrderAlreadyCancelledException(id);
        }

        if (!canBeCancelled(order.getOrderStatus())) {
            throw new OrderCancellationNotAllowedException(id, order.getOrderStatus());
        }

        applyCancellation(order, reason);

        var savedOrder = orderRepository.save(order);
        orderMetrics.recordOrderCancelled(savedOrder, previousStatus);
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

    public OrderDto update(UUID id, OrderDto dto) {
        Order order = orderRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Entity with id `%s` not found".formatted(id)));
        orderMapper.updateWithNull(dto, order);
        Order resultOrder = orderRepository.save(order);
        cachedOrderFacade.putOrder(resultOrder);
        return orderMapper.toOrderDto(resultOrder);
    }

    @CacheEvict(cacheNames = "orders", key = "#id")
    public OrderDto delete(UUID id) {
        Order order = orderRepository.findById(id).orElse(null);
        if (order != null) {
            orderRepository.delete(order);
        }
        return orderMapper.toOrderDto(order);
    }
}
