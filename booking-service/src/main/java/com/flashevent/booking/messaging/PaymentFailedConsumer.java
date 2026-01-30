package com.flashevent.booking.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashevent.booking.client.InventoryServiceClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Saga (Choreography): On PaymentFailedEvent, release the seat so inventory is consistent.
 */
@Component
public class PaymentFailedConsumer {

    private final ObjectMapper objectMapper;
    private final InventoryServiceClient inventoryClient;

    public PaymentFailedConsumer(ObjectMapper objectMapper, InventoryServiceClient inventoryClient) {
        this.objectMapper = objectMapper;
        this.inventoryClient = inventoryClient;
    }

    @KafkaListener(topics = BookingKafkaConfig.TOPIC_PAYMENT_EVENTS, groupId = "booking-saga")
    public void onPaymentEvent(String message) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = objectMapper.readValue(message, Map.class);
            String type = (String) payload.get("type");
            if (!"PaymentFailedEvent".equals(type)) {
                return;
            }
            Object eventIdObj = payload.get("eventId");
            if (eventIdObj == null) {
                return;
            }
            long eventId = eventIdObj instanceof Number ? ((Number) eventIdObj).longValue() : Long.parseLong(eventIdObj.toString());
            if (eventId <= 0) return;
            inventoryClient.release(eventId, 1);
        } catch (Exception e) {
            // log and skip; avoid blocking consumer
        }
    }
}
