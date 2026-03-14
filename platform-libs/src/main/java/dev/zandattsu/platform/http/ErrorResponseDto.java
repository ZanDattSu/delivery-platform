package dev.zandattsu.platform.http;


import java.time.LocalDateTime;

public record ErrorResponseDto(
        String message,
        String detailedMessage,
        LocalDateTime timestamp
) {
}
