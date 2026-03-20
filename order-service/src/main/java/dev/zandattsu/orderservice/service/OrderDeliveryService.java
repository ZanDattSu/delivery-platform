package dev.zandattsu.orderservice.service;

import dev.zandattsu.orderservice.domain.OrderJpaRepository;
import dev.zandattsu.orderservice.entity.Order;
import dev.zandattsu.orderservice.exception.InvalidOrderStateException;
import dev.zandattsu.platform.http.order.OrderStatus;
import dev.zandattsu.platform.kafka.DeliveryAssignedEvent;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderDeliveryService {

    private final OrderJpaRepository orderRepository;
    private final OrderQueryService orderQueryService;
    private final CachedOrderFacade cachedOrderFacade;
    private final OrderMetrics orderMetrics;

    @Transactional
    public void processDeliveryAssigned(DeliveryAssignedEvent event) {
        var order = orderQueryService.getOrderById(event.orderId());
        var previousStatus = order.getOrderStatus();

        if (order.getOrderStatus() == OrderStatus.DELIVERY_ASSIGNED) {
            log.info("Delivery already assigned for orderId={}, duplicate event ignored", order.getId());
            return;
        }

        if (order.getOrderStatus() != OrderStatus.PAID) {
            processIncorrectDeliveryState(order);
        }

        order.setOrderStatus(OrderStatus.DELIVERY_ASSIGNED);
        order.setCourierName(event.courierName());
        order.setEtaMinutes(event.etaMinutes());

        log.info("Order delivery assigned processed: orderId={}", order.getId());

        var savedOrder = orderRepository.save(order);
        orderMetrics.recordDeliveryAssigned(savedOrder, previousStatus);
        cachedOrderFacade.putOrder(savedOrder);
    }

    private void processIncorrectDeliveryState(Order order) {
        if (order.getOrderStatus() == OrderStatus.DELIVERY_ASSIGNED) {
            log.info("Order delivery already processed: orderId={}", order.getId());
        } else {
            log.error("Trying to assign delivery but order have incorrect state: state={}", order.getOrderStatus());
            throw new InvalidOrderStateException(order.getId(), OrderStatus.PAID, order.getOrderStatus());
        }
    }
}
