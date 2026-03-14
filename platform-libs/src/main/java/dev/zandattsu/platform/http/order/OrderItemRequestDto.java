package dev.zandattsu.platform.http.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record OrderItemRequestDto(
        @NotNull UUID itemId,
        @NotNull @Positive Integer quantity,
        @NotBlank @Size(max = 255) String name
) {
}
