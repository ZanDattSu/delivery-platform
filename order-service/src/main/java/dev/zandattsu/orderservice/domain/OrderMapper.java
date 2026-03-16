package dev.zandattsu.orderservice.domain;

import dev.zandattsu.orderservice.entity.Order;
import dev.zandattsu.platform.http.order.CreateOrderRequest;
import dev.zandattsu.platform.http.order.OrderDto;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE, componentModel = "spring", uses = {OrderItemMapper.class})
public interface OrderMapper {

    Order toEntity(CreateOrderRequest requestDto);

    OrderDto toOrderDto(Order order);

    @AfterMapping
    default void linkItems(@MappingTarget Order order) {
        order
                .getItems()
                .forEach(item -> item.setOrder(order));
    }

    void updateWithNull(OrderDto orderDto, @MappingTarget Order order);
}