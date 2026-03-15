package dev.zandattsu.orderservice.exception;

import java.util.UUID;

public class OrderAlreadyCancelledException extends RuntimeException {
    public OrderAlreadyCancelledException(UUID orderId) {
        super("Order is already cancelled: " + orderId);
    }
}
