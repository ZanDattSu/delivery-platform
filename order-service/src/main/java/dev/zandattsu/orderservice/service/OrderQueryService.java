package dev.zandattsu.orderservice.service;

import dev.zandattsu.orderservice.domain.OrderItemJpaRepository;
import dev.zandattsu.orderservice.domain.OrderJpaRepository;
import dev.zandattsu.orderservice.entity.Order;
import dev.zandattsu.orderservice.entity.OrderItem;
import dev.zandattsu.orderservice.exception.OrderItemNotFoundException;
import dev.zandattsu.orderservice.exception.OrderNotFoundException;
import dev.zandattsu.platform.http.order.OrderHistoryDto;
import dev.zandattsu.platform.http.order.OrderHistoryItemDto;
import dev.zandattsu.platform.http.order.OrderHistoryPageDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderQueryService {

    private static final int PAGE_SIZE = 10;

    private final OrderJpaRepository orderRepository;
    private final OrderItemJpaRepository orderItemRepository;

    public Order getOrderById(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
    }

    public OrderItem getOrderItemById(UUID id) {
        var orderItemOptional = orderItemRepository.findById(id);
        return orderItemOptional.orElseThrow(() -> new OrderItemNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public OrderHistoryPageDto getOrderHistory(UUID customerId, int page) {
        var pageRequest = PageRequest.of(
                page,
                PAGE_SIZE,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Page<OrderHistoryDto> orderHistoryPage =
                orderRepository.findOrderHistoryBaseByCustomerId(customerId, pageRequest);

        if (orderHistoryPage.isEmpty()) {
            return toOrderHistoryPageDto(List.of(), orderHistoryPage);
        }

        var orderIds = orderHistoryPage.getContent().stream()
                .map(OrderHistoryDto::orderId)
                .toList();

        var orderItems = orderItemRepository.findAllByOrderIds(orderIds);

        Map<UUID, List<String>> itemNamesByOrderId = groupItemNamesByOrderId(orderItems);

        var orderHistoryItems = buildOrderHistoryItems(
                orderHistoryPage.getContent(),
                itemNamesByOrderId
        );

        return toOrderHistoryPageDto(orderHistoryItems, orderHistoryPage);
    }

    private OrderHistoryPageDto toOrderHistoryPageDto(
            List<OrderHistoryItemDto> items,
            Page<OrderHistoryDto> page
    ) {
        return new OrderHistoryPageDto(
                items,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }

    private Map<UUID, List<String>> groupItemNamesByOrderId(List<OrderItem> orderItems) {
        return orderItems.stream()
                .collect(Collectors.groupingBy(
                        item -> item.getOrder().getId(),
                        LinkedHashMap::new,
                        Collectors.mapping(
                                OrderItem::getName,
                                Collectors.toList()
                        )
                ));
    }

    private List<OrderHistoryItemDto> buildOrderHistoryItems(
            List<OrderHistoryDto> orders,
            Map<UUID, List<String>> itemNamesByOrderId
    ) {
        return orders.stream()
                .map(order -> new OrderHistoryItemDto(
                        order.orderId(),
                        order.status(),
                        order.totalAmount(),
                        order.address(),
                        order.createdAt(),
                        order.itemsCount(),
                        itemNamesByOrderId.getOrDefault(order.orderId(), List.of())
                                .stream()
                                .limit(2)
                                .toList(),
                        order.etaMinutes()
                ))
                .toList();
    }

}
