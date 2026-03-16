package dev.zandattsu.platform.http.order;

import jakarta.validation.constraints.NotBlank;

public record CancelOrderRequest(
        @NotBlank String cancelReason
) {
}