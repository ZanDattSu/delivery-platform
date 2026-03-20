package dev.zandattsu.orderservice.api;

import dev.zandattsu.orderservice.domain.OrderItemMapper;
import dev.zandattsu.orderservice.domain.OrderMapper;
import dev.zandattsu.orderservice.external.OrderPaymentRequest;
import dev.zandattsu.orderservice.service.CachedOrderFacade;
import dev.zandattsu.orderservice.service.OrderPaymentService;
import dev.zandattsu.orderservice.service.OrderQueryService;
import dev.zandattsu.orderservice.service.OrderService;
import dev.zandattsu.platform.http.order.*;
import io.micrometer.observation.annotation.Observed;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderQueryService orderQueryService;
    private final CachedOrderFacade cachedOrderFacade;
    private final OrderPaymentService orderPaymentService;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;

    @PostMapping
    public OrderDto createOrder(@Valid @RequestBody CreateOrderRequest request) {
        log.info("Creating order: request={}", request);
        var createdOrder = orderService.create(orderMapper.toEntity(request));
        return orderMapper.toOrderDto(createdOrder);
    }

    @GetMapping("/{id}")
    public OrderDto getOrderById(@PathVariable UUID id) {
        log.info("Get order with id = {}", id);
        return cachedOrderFacade.getOrderById(id);
    }

    @GetMapping("/item/{id}")
    public OrderItemDto getOrderItemById(@PathVariable UUID id) {
        log.info("Get order item with id = {}", id);
        return orderItemMapper.toOrderItemDto(orderQueryService.getOrderItemById(id));
    }

    @PatchMapping("/{id}/pay")
    public OrderDto payOrder(
            @PathVariable UUID id,
            @Valid @RequestBody OrderPaymentRequest request
    ) {
        log.info("Pay order with id = {}", id);
        var order = orderPaymentService.processPayment(id, request.paymentMethod());
        return orderMapper.toOrderDto(order);
    }

    @PatchMapping("/{id}/cancel")
    public OrderDto cancelOrder(
            @PathVariable UUID id,
            @Valid @RequestBody CancelOrderRequest request
    ) {
        log.info("Cancel order with id = {}", id);
        var order = orderService.cancelOrder(id, request.cancelReason());
        return orderMapper.toOrderDto(order);
    }

    @GetMapping("/history")
    public OrderHistoryPageDto getOrderHistory(
            @RequestParam UUID customerId,
            @RequestParam(defaultValue = "0") int page
    ) {
        log.info("Get order history for customerId={}, page={}", customerId, page);
        return orderQueryService.getOrderHistory(customerId, page);
    }

    @PutMapping("/{id}")
    public OrderDto update(@PathVariable UUID id, @RequestBody OrderDto dto) {
        return  orderService.update(id, dto);
    }

    @DeleteMapping("/{id}")
    public OrderDto delete(@PathVariable UUID id) {
        return orderService.delete(id);
    }
}
