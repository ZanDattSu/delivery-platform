package dev.zandattsu.orderservice.service;

import dev.zandattsu.orderservice.domain.OrderMapper;
import dev.zandattsu.orderservice.entity.Order;
import dev.zandattsu.platform.http.order.OrderDto;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CachedOrderFacade {

    private final OrderQueryService orderQueryService;
    private final OrderMapper orderMapper;

    @Cacheable(cacheNames = "orders", key = "#orderId", sync = true)
    public OrderDto getOrderById(UUID orderId) {
        Order order = orderQueryService.getOrderById(orderId);
        return orderMapper.toOrderDto(order);
    }

    @CachePut(cacheNames = "orders", key = "#order.id")
    public OrderDto putOrder(Order order) {
        return orderMapper.toOrderDto(order);
    }
}
