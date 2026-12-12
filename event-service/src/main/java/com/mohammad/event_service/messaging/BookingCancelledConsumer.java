package com.mohammad.event_service.messaging;

import com.mohammad.event_service.service.BookingEventInventoryService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class BookingCancelledConsumer {

    private final BookingEventInventoryService bookingEventInventoryService;

    public BookingCancelledConsumer(BookingEventInventoryService bookingEventInventoryService) {
        this.bookingEventInventoryService = bookingEventInventoryService;
    }

    @RabbitListener(queues = "${app.rabbitmq.booking-cancelled-queue}")
    public void handleBookingCancelled(BookingCancelledEvent event) {
        System.out.println("Received booking cancelled event:");
        System.out.println("Booking ID: " + event.getBookingId());
        System.out.println("Event ID: " + event.getEventId());
        System.out.println("User ID: " + event.getUserId());
        System.out.println("Ticket Types: " + event.getTicketTypes());

        bookingEventInventoryService.handleBookingCancelled(event);
    }
}