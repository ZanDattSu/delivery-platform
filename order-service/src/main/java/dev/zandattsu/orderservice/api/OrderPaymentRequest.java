package dev.zandattsu.orderservice.api;

import dev.zandattsu.platform.http.payment.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public record OrderPaymentRequest(
        @NotNull PaymentMethod paymentMethod
) {}
