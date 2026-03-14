package dev.zandattsu.platform.http.order;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemDto(
        UUID id,
        UUID itemId,
        Integer quantity,
        String name,
        BigDecimal priceAtPurchase
) {
}
