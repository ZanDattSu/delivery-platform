package dev.zandattsu.platform.http.payment;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.UUID;

@Builder
public record CreatePaymentRequestDto(
        @NotNull UUID orderId,
        @NotNull @Positive BigDecimal amount,
        @NotNull PaymentMethod paymentMethod
) {
}
