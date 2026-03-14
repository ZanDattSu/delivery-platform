package dev.zandattsu.orderservice.exception;

import java.util.UUID;

public class OrderItemNotFoundException extends RuntimeException {

    public OrderItemNotFoundException(UUID orderItemId) {
        super("Order item with id '%s' was not found".formatted(orderItemId));
    }
}
