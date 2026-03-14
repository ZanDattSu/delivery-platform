package dev.zandattsu.platform.http.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

public record CreateOrderRequestDto(
        @NotNull UUID customerId,
        @NotBlank @Size(max = 255) String address,
        @NotEmpty Set<@Valid @NotNull OrderItemRequestDto> items
) {
}
