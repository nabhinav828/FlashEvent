package com.flashevent.booking.repository;

import com.flashevent.booking.domain.EventInventory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EventInventoryRepository extends JpaRepository<EventInventory, Long> {

    Optional<EventInventory> findByEventId(Long eventId);
}
