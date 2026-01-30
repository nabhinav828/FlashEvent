package com.flashevent.booking.config;

import com.flashevent.booking.domain.EventInventory;
import com.flashevent.booking.repository.EventInventoryRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Seeds event and inventory for load testing. Event 1 has 50 seats (Phase 1 oversell demo).
 */
@Component
@Order(1)
public class DataInitializer {

    private final EventInventoryRepository inventoryRepository;

    public DataInitializer(EventInventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    @PostConstruct
    @Transactional
    public void init() {
        long eventId = 1L;
        Optional<EventInventory> existing = inventoryRepository.findByEventId(eventId);
        if (existing.isEmpty()) {
            EventInventory inv = new EventInventory();
            inv.setEventId(eventId);
            inv.setTotalSeats(50);
            inv.setAvailableSeats(50);
            inventoryRepository.save(inv);
        }
    }
}
