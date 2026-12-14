package com.mohammad.event_service.service;

import com.mohammad.event_service.dto.EventTicketTypeData;
import com.mohammad.event_service.entity.BookingEventType;
import com.mohammad.event_service.messaging.BookingCancelledEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingEventInventoryService {

    private final TicketTypeService ticketTypeService;
    private final ProcessedBookingEventService processedBookingEventService;

    public BookingEventInventoryService(
            TicketTypeService ticketTypeService,
            ProcessedBookingEventService processedBookingEventService
    ) {
        this.ticketTypeService = ticketTypeService;
        this.processedBookingEventService = processedBookingEventService;
    }

    @Transactional
    public void handleBookingCancelled(BookingCancelledEvent event) {
        if (processedBookingEventService.alreadyProcessed(
                event.getBookingId(),
                BookingEventType.BOOKING_CANCELLED
        )) {
            return;
        }

        EventTicketTypeData releaseRequest = new EventTicketTypeData(
                event.getEventId().intValue(),
                event.getTicketTypes()
        );

        ticketTypeService.releaseTickets(releaseRequest);

        processedBookingEventService.markAsProcessed(
                event.getBookingId(),
                BookingEventType.BOOKING_CANCELLED
        );
    }

    @Transactional
    public void handlePaymentCompleted(com.mohammad.event_service.messaging.PaymentCompletedEvent event) {
        // this is a test for DLQ integration
        // throw new RuntimeException("Payment completed event already processed");

        if (processedBookingEventService.alreadyProcessed(
                event.getBookingId(),
                BookingEventType.BOOKING_CANCELLED
        )) {
            return;
        }

        processedBookingEventService.markAsProcessed(
                event.getBookingId(),
                BookingEventType.PAYMENT_COMPLETED
        );
    }
}