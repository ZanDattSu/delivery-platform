package dev.zandattsu.orderservice.domain;

import dev.zandattsu.platform.http.order.CreateOrderRequestDto;
import dev.zandattsu.platform.http.order.OrderDto;
import dev.zandattsu.orderservice.entity.Order;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE, componentModel = "spring")
public interface OrderMapper {

    Order toEntity(CreateOrderRequestDto requestDto);

    OrderDto toOrderDto(Order order);

    @AfterMapping
    default void linkItems(@MappingTarget Order order) {
        order
                .getItems()
                .forEach(item -> item.setOrder(order));
    }
}