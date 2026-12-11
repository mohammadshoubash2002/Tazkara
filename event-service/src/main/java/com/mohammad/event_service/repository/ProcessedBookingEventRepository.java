package com.mohammad.event_service.repository;

import com.mohammad.event_service.entity.BookingEventType;
import com.mohammad.event_service.entity.ProcessedBookingEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProcessedBookingEventRepository extends JpaRepository<ProcessedBookingEvent, Long> {

    boolean existsByBookingIdAndEventType(Long bookingId, BookingEventType eventType);
}