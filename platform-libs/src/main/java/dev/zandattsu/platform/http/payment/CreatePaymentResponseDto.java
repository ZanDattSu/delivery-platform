package dev.zandattsu.platform.http.payment;

import java.math.BigDecimal;
import java.util.UUID;

public record CreatePaymentResponseDto(
        UUID paymentId,
        UUID orderId,
        BigDecimal amount,
        PaymentStatus paymentStatus,
        PaymentMethod paymentMethod
) {
}
