package dev.zandattsu.orderservice.domain;

import dev.zandattsu.orderservice.entity.Order;
import dev.zandattsu.platform.http.order.OrderHistoryDto;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface OrderJpaRepository extends JpaRepository<Order, UUID> {

    @Query("""
            select new dev.zandattsu.platform.http.order.OrderHistoryDto(
                o.id,
                o.orderStatus,
                o.totalAmount,
                o.address,
                o.createdAt,
                count(oi.id),
                o.etaMinutes
            )
            from Order o
            left join o.items oi
            where o.customerId = :customerId
            group by
                o.id,
                o.orderStatus,
                o.totalAmount,
                o.address,
                o.createdAt,
                o.etaMinutes
            order by o.createdAt desc
            """)
    Page<OrderHistoryDto> findOrderHistoryBaseByCustomerId(
            @Param("customerId") UUID customerId,
            Pageable pageable
    );
}
