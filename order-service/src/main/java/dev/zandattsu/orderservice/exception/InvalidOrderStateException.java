package dev.zandattsu.orderservice.exception;

import dev.zandattsu.platform.http.order.OrderStatus;

import java.util.UUID;

public class InvalidOrderStateException extends RuntimeException {

    public InvalidOrderStateException(UUID orderId, OrderStatus expected, OrderStatus actual) {
        super("Order '%s' has status '%s', expected '%s'".formatted(orderId, actual, expected));
    }
}
