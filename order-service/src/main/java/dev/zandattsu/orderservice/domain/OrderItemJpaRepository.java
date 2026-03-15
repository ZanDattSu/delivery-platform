package dev.zandattsu.orderservice.domain;

import dev.zandattsu.orderservice.entity.OrderItem;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface OrderItemJpaRepository extends JpaRepository<OrderItem, UUID> {

    @Query("""
            select oi
            from OrderItem oi
            where oi.order.id in :orderIds
            order by oi.order.id asc, oi.name asc
            """)
    List<OrderItem> findAllByOrderIds(
            @Param("orderIds") Collection<UUID> orderIds);
}
