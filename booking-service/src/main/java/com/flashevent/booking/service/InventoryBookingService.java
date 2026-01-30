package com.flashevent.booking.service;

import com.flashevent.booking.client.InventoryServiceClient;
import com.flashevent.booking.domain.Reservation;
import com.flashevent.booking.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Phase 2: Uses Inventory Service (Redis + distributed lock) for reserve.
 * No overselling under concurrent load.
 */
@Service
public class InventoryBookingService {

    private final InventoryServiceClient inventoryClient;
    private final ReservationRepository reservationRepository;

    public InventoryBookingService(InventoryServiceClient inventoryClient,
                                   ReservationRepository reservationRepository) {
        this.inventoryClient = inventoryClient;
        this.reservationRepository = reservationRepository;
    }

    @Transactional
    public Optional<Long> bookTicket(Long eventId, String userId) {
        if (!inventoryClient.reserve(eventId, 1)) {
            return Optional.empty();
        }
        Reservation r = new Reservation();
        r.setEventId(eventId);
        r.setUserId(userId);
        r = reservationRepository.save(r);
        return Optional.of(r.getId());
    }
}
