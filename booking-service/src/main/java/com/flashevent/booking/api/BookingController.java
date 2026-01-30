package com.flashevent.booking.api;

import com.flashevent.booking.client.InventoryServiceClient;
import com.flashevent.booking.messaging.TicketRequestEvent;
import com.flashevent.booking.messaging.TicketRequestProducer;
import com.flashevent.booking.repository.ReservationRepository;
import com.flashevent.booking.service.InventoryBookingService;
import com.flashevent.booking.service.NaiveBookingService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class BookingController {

    private final NaiveBookingService naiveBookingService;
    private final InventoryBookingService inventoryBookingService;
    private final InventoryServiceClient inventoryClient;
    private final ReservationRepository reservationRepository;
    private final TicketRequestProducer ticketRequestProducer; // optional when Kafka disabled

    @Value("${booking.use-inventory-service:true}")
    private boolean useInventoryService;

    @Value("${booking.use-async-booking:false}")
    private boolean useAsyncBooking;

    public BookingController(NaiveBookingService naiveBookingService,
                             InventoryBookingService inventoryBookingService,
                             InventoryServiceClient inventoryClient,
                             ReservationRepository reservationRepository,
                             @Autowired(required = false) TicketRequestProducer ticketRequestProducer) {
        this.naiveBookingService = naiveBookingService;
        this.inventoryBookingService = inventoryBookingService;
        this.inventoryClient = inventoryClient;
        this.reservationRepository = reservationRepository;
        this.ticketRequestProducer = ticketRequestProducer;
    }

    /**
     * Phase 1 (booking.use-inventory-service=false): Naive JDBC — load test shows overselling.
     * Phase 2: Sync Inventory Service (Redis + lock) — no overselling.
     * Phase 3 (booking.use-async-booking=true): Publish to Kafka, return accepted; Order Processor does reserve + DB.
     */
    @PostMapping("/book-ticket")
    public ResponseEntity<BookTicketResponse> bookTicket(@Valid @RequestBody BookTicketRequest request) {
        if (useAsyncBooking && ticketRequestProducer != null) { // Phase 3
            TicketRequestEvent event = TicketRequestEvent.of(request.getEventId(), request.getUserId());
            ticketRequestProducer.send(event);
            return ResponseEntity.ok(BookTicketResponse.accepted(event.getRequestId()));
        }
        boolean useInventory = useInventoryService && inventoryClient.isAvailable();
        var reservationId = useInventory
                ? inventoryBookingService.bookTicket(request.getEventId(), request.getUserId())
                : naiveBookingService.bookTicket(request.getEventId(), request.getUserId());
        if (reservationId.isPresent()) {
            return ResponseEntity.ok(BookTicketResponse.ok(reservationId.get()));
        }
        return ResponseEntity.ok(BookTicketResponse.soldOut());
    }

    /**
     * Returns reservation count per event for load-test verification (overselling check).
     */
    @GetMapping("/reservations/count")
    public ResponseEntity<Map<String, Object>> reservationCount(@RequestParam Long eventId) {
        long count = reservationRepository.countByEventId(eventId);
        return ResponseEntity.ok(Map.of("eventId", eventId, "reservationCount", count));
    }
}
