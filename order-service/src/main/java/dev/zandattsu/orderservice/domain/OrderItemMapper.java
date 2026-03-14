package dev.zandattsu.orderservice.domain;

import dev.zandattsu.platform.http.order.OrderItemDto;
import dev.zandattsu.orderservice.entity.OrderItem;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE, componentModel = MappingConstants.ComponentModel.SPRING)
public interface OrderItemMapper {
    OrderItem toEntity(OrderItemDto orderItemDto);

    OrderItemDto toOrderItemDto(OrderItem orderItem);
}