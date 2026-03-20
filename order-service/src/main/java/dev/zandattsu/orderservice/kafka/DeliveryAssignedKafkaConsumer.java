package dev.zandattsu.orderservice.kafka;

import dev.zandattsu.orderservice.service.OrderDeliveryService;
import dev.zandattsu.orderservice.service.OrderMetrics;
import dev.zandattsu.platform.kafka.DeliveryAssignedEvent;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.annotation.KafkaListener;

@Slf4j
@EnableKafka
@Configuration
@AllArgsConstructor
public class DeliveryAssignedKafkaConsumer {

    private final OrderDeliveryService orderDeliveryService;
    private final OrderMetrics orderMetrics;

    @KafkaListener(
            topics = "${delivery-assigned-topic}",
            containerFactory = "deliveryAssignedEventListenerFactory"
    )
    public void listen(DeliveryAssignedEvent event) {
        log.info("Received delivery assigned event: {}", event);
        try {
            orderDeliveryService.processDeliveryAssigned(event);
            orderMetrics.recordDeliveryEventProcessed();
        } catch (RuntimeException ex) {
            orderMetrics.recordDeliveryEventFailed();
            throw ex;
        }
    }
}
