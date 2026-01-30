package com.flashevent.booking.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class BookingKafkaConfig {

    public static final String TOPIC_TICKET_REQUESTS = "ticket-requests";
    public static final String TOPIC_ORDER_EVENTS = "order-events";
    public static final String TOPIC_PAYMENT_EVENTS = "payment-events";

    @Bean
    public NewTopic ticketRequestsTopic() {
        return TopicBuilder.name(TOPIC_TICKET_REQUESTS).partitions(4).replicationFactor(1).build();
    }

    @Bean
    public NewTopic orderEventsTopic() {
        return TopicBuilder.name(TOPIC_ORDER_EVENTS).partitions(4).replicationFactor(1).build();
    }

    @Bean
    public NewTopic paymentEventsTopic() {
        return TopicBuilder.name(TOPIC_PAYMENT_EVENTS).partitions(4).replicationFactor(1).build();
    }
}
