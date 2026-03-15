package dev.zandattsu.platform.http.order;

import java.util.List;

public record OrderHistoryPageDto(
        List<OrderHistoryItemDto> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}