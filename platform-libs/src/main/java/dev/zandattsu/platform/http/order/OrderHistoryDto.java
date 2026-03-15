package dev.zandattsu.platform.http.order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record OrderHistoryDto(
        UUID orderId,
        OrderStatus status,
        BigDecimal totalAmount,
        String address,
        OffsetDateTime createdAt,
        Long itemsCount,
        Integer etaMinutes
) {}