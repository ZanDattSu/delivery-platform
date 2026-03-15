package dev.zandattsu.orderservice.exception;

import dev.zandattsu.platform.http.order.OrderStatus;

import java.util.UUID;

public class OrderCancellationNotAllowedException extends RuntimeException {
    public OrderCancellationNotAllowedException(UUID orderId, OrderStatus status) {
        super("Order " + orderId + " cannot be cancelled in status " + status);
    }
}
