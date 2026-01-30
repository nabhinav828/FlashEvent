package com.flashevent.payment.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class PaymentEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${payment.kafka.topic.success:payment-events}")
    private String successTopic;

    @Value("${payment.kafka.topic.failed:payment-events}")
    private String failedTopic;

    public PaymentEventPublisher(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publishSuccess(String transactionId, String userId, BigDecimal amount, Long eventId) {
        publish(successTopic, "PaymentSuccessEvent", transactionId, userId, amount, true, eventId);
    }

    public void publishFailed(String transactionId, String userId, BigDecimal amount, Long eventId) {
        publish(failedTopic, "PaymentFailedEvent", transactionId, userId, amount, false, eventId);
    }

    private void publish(String topic, String type, String transactionId, String userId, BigDecimal amount, boolean success, Long eventId) {
        Map<String, Object> payload = Map.of(
                "type", type,
                "transactionId", transactionId,
                "userId", userId,
                "amount", amount != null ? amount.toString() : "0",
                "success", success,
                "eventId", eventId != null ? eventId : 0,
                "timestamp", System.currentTimeMillis()
        );
        try {
            String json = objectMapper.writeValueAsString(payload);
            kafkaTemplate.send(topic, transactionId, json);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
}
