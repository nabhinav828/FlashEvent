package com.flashevent.booking.repository;

import com.flashevent.booking.domain.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    long countByEventId(Long eventId);
}
