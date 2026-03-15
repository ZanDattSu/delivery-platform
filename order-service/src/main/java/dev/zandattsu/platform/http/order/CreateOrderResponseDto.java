package dev.zandattsu.platform.http.order;

import dev.zandattsu.orderservice.entity.Order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;

/**
 * DTO for {@link Order}
 */
public record CreateOrderResponseDto(
        UUID id,
        UUID customerId,
        String address,
        BigDecimal totalAmount,
        String courierName,
        OrderStatus orderStatus,
        Integer etaMinutes,
        String cancelReason,
        OffsetDateTime cancelledAt,
        Set<OrderItemDto> items
) {
}