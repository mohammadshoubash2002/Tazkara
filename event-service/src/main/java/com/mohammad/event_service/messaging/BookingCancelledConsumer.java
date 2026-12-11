package com.mohammad.event_service.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class BookingCancelledConsumer {
    @RabbitListener(queues = "${app.rabbitmq.booking-cancelled-queue}")
    public void handleBookingCancelled(BookingCancelledEvent event) {
        System.out.println("Received booking cancelled event:");
        System.out.println("Booking ID: " + event.getBookingId());
        System.out.println("Event ID: " + event.getEventId());
        System.out.println("User ID: " + event.getUserId());
        System.out.println("Quantity: " + event.getQuantity());

        // reserve tickets logic goes here.
    }
}
