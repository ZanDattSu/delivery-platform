package dev.zandattsu.deliveryservice.service;

import dev.zandattsu.deliveryservice.entity.Delivery;
import dev.zandattsu.deliveryservice.entity.DeliveryJpaRepository;
import dev.zandattsu.platform.kafka.DeliveryAssignedEvent;
import dev.zandattsu.platform.kafka.OrderPaidEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryService {

    private final DeliveryJpaRepository deliveryRepository;
    private final KafkaTemplate<UUID, DeliveryAssignedEvent> kafkaTemplate;

    @Value("${delivery-assigned-topic}")
    private String deliveryAssignedTopic;

    public void processOrderPaid(OrderPaidEvent event) {
        if (event == null || event.orderId() == null) {
            log.info("OrderPaidEvent must contain non-null orderId");
            return;
        }

        var orderId = event.orderId();
        var found = deliveryRepository.findByOrderId(orderId);
        if (found.isPresent()) {
            log.info("found order delivery was already assigned: delivery={}", found.get());
            return;
        }

        sendDeliveryAssignedEvent(assignDelivery(orderId));
    }

    private Delivery assignDelivery(UUID orderId) {
        var delivery = new Delivery();

        delivery.setOrderId(orderId);
        delivery.setCourierName("courier-" + ThreadLocalRandom.current().nextInt(100));
        delivery.setEtaMinutes(ThreadLocalRandom.current().nextInt(10, 45));

        log.info("saved order delivery was assigned: delivery={}", delivery);

        return deliveryRepository.save(delivery);
    }

    private void sendDeliveryAssignedEvent(Delivery assignedDelivery) {
        kafkaTemplate.send(
                deliveryAssignedTopic,
                assignedDelivery.getOrderId(),
                DeliveryAssignedEvent.builder()
                        .courierName(assignedDelivery.getCourierName())
                        .orderId(assignedDelivery.getOrderId())
                        .etaMinutes(assignedDelivery.getEtaMinutes())
                        .build()
        ).thenAccept(result -> log.info("delivery assigned event sent: deliveryId={}", assignedDelivery.getId()));
    }
}
