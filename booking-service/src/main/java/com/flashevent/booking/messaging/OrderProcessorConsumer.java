package com.flashevent.booking.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashevent.booking.client.InventoryServiceClient;
import com.flashevent.booking.domain.Reservation;
import com.flashevent.booking.repository.ReservationRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Phase 3: Consumes ticket-requests, reserves inventory, writes reservation, publishes SeatReservedEvent.
 * Turns traffic spike into a stream so DB is not hammered at once.
 */
@Component
public class OrderProcessorConsumer {

    private final ObjectMapper objectMapper;
    private final InventoryServiceClient inventoryClient;
    private final ReservationRepository reservationRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OrderProcessorConsumer(ObjectMapper objectMapper,
                                  InventoryServiceClient inventoryClient,
                                  ReservationRepository reservationRepository,
                                  KafkaTemplate<String, String> kafkaTemplate) {
        this.objectMapper = objectMapper;
        this.inventoryClient = inventoryClient;
        this.reservationRepository = reservationRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(topics = BookingKafkaConfig.TOPIC_TICKET_REQUESTS, groupId = "booking-order-processor")
    public void process(String message) {
        try {
            TicketRequestEvent event = objectMapper.readValue(message, TicketRequestEvent.class);
            if (!inventoryClient.isAvailable()) {
                return;
            }
            if (!inventoryClient.reserve(event.getEventId(), 1)) {
                return; // sold out
            }
            Reservation r = saveReservation(event);
            publishSeatReserved(event, r.getId());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Transactional
    public Reservation saveReservation(TicketRequestEvent event) {
        Reservation r = new Reservation();
        r.setEventId(event.getEventId());
        r.setUserId(event.getUserId());
        return reservationRepository.save(r);
    }

    private void publishSeatReserved(TicketRequestEvent event, Long reservationId) {
        try {
            SeatReservedEvent ev = new SeatReservedEvent();
            ev.setRequestId(event.getRequestId());
            ev.setReservationId(reservationId);
            ev.setEventId(event.getEventId());
            ev.setUserId(event.getUserId());
            ev.setTimestamp(System.currentTimeMillis());
            String json = objectMapper.writeValueAsString(ev);
            kafkaTemplate.send(BookingKafkaConfig.TOPIC_ORDER_EVENTS, event.getRequestId(), json);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
