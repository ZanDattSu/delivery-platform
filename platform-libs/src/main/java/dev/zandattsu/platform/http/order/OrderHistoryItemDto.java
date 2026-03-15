package dev.zandattsu.platform.http.order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record OrderHistoryItemDto(
        UUID orderId,
        OrderStatus status,
        BigDecimal totalAmount,
        String address,
        OffsetDateTime createdAt,
        Long itemsCount,
        List<String> itemsPreview,
        Integer etaMinutes
) {}