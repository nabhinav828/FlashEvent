package com.flashevent.booking.service;

import com.flashevent.booking.domain.EventInventory;
import com.flashevent.booking.domain.Reservation;
import com.flashevent.booking.repository.EventInventoryRepository;
import com.flashevent.booking.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Phase 1: Naive implementation. No distributed lock, no Redis.
 * Read available_seats, if > 0 then decrement and insert reservation.
 * Under concurrent load this causes overselling (race condition).
 */
@Service
public class NaiveBookingService {

    private final EventInventoryRepository inventoryRepository;
    private final ReservationRepository reservationRepository;

    public NaiveBookingService(EventInventoryRepository inventoryRepository,
                               ReservationRepository reservationRepository) {
        this.inventoryRepository = inventoryRepository;
        this.reservationRepository = reservationRepository;
    }

    @Transactional
    public Optional<Long> bookTicket(Long eventId, String userId) {
        Optional<EventInventory> opt = inventoryRepository.findByEventId(eventId);
        if (opt.isEmpty()) {
            return Optional.empty();
        }
        EventInventory inv = opt.get();
        if (inv.getAvailableSeats() <= 0) {
            return Optional.empty();
        }
        // Race: two threads can both see availableSeats > 0 here
        inv.setAvailableSeats(inv.getAvailableSeats() - 1);
        inventoryRepository.save(inv);

        Reservation r = new Reservation();
        r.setEventId(eventId);
        r.setUserId(userId);
        r = reservationRepository.save(r);
        return Optional.of(r.getId());
    }
}
