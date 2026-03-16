package dev.zandattsu.platform.http.order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;

public record OrderDto(
        UUID id,
        UUID customerId,
        String address,
        BigDecimal totalAmount,
        String courierName,
        OrderStatus orderStatus,
        Integer etaMinutes,
        String cancelReason,
        OffsetDateTime createdAt,
        OffsetDateTime cancelledAt,
        Set<OrderItemDto> items
) {
}
