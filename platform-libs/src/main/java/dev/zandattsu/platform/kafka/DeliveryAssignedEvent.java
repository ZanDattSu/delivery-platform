package dev.zandattsu.platform.kafka;

import lombok.Builder;

import java.util.UUID;

@Builder
public record DeliveryAssignedEvent(
        UUID orderId,
        String courierName,
        Integer etaMinutes
) {}
