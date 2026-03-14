package dev.zandattsu.platform.kafka;

import dev.zandattsu.platform.http.payment.PaymentMethod;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.UUID;

@Builder
public record OrderPaidEvent(
        UUID orderId,
        UUID paymentId,
        BigDecimal amount,
        PaymentMethod paymentMethod
) {}
