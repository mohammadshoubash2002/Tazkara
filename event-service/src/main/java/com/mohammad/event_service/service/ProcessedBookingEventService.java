package com.mohammad.event_service.service;

import com.mohammad.event_service.entity.BookingEventType;
import com.mohammad.event_service.entity.ProcessedBookingEvent;
import com.mohammad.event_service.repository.ProcessedBookingEventRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class ProcessedBookingEventService {

    private final ProcessedBookingEventRepository processedBookingEventRepository;

    public ProcessedBookingEventService(ProcessedBookingEventRepository processedBookingEventRepository) {
        this.processedBookingEventRepository = processedBookingEventRepository;
    }

    public boolean alreadyProcessed(Long bookingId, BookingEventType eventType) {
        return processedBookingEventRepository.existsByBookingIdAndEventType(bookingId, eventType);
    }

    public void markAsProcessed(Long bookingId, BookingEventType eventType) {
        ProcessedBookingEvent processedBookingEvent = new ProcessedBookingEvent(
                bookingId,
                eventType,
                LocalDateTime.now()
        );

        processedBookingEventRepository.save(processedBookingEvent);
    }
}