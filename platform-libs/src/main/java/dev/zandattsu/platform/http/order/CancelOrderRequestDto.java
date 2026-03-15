package dev.zandattsu.platform.http.order;

import jakarta.validation.constraints.NotBlank;

public record CancelOrderRequestDto(
        @NotBlank String cancelReason
) {
}