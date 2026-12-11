package com.mohammad.event_service.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class BookingCancelledConsumer {
    @RabbitListener(queues = "${app.rabbitmq.booking-cancelled-queue}")
    public void handleBookingCancelled(BookingCancelledEvent event) {
        System.out.println("Received booking cancelled event:");
        System.out.println("Booking ID: " + event.getBookingId());
        System.out.println("Event ID: " + event.getEventId());
        System.out.println("User ID: " + event.getUserId());

        Map<String, Integer> ticketTypes = event.getTicketTypes();

        for (Map.Entry<String, Integer> entry : ticketTypes.entrySet()) {
            String ticketType = entry.getKey();
            Integer quantity = entry.getValue();
            System.out.println("Ticket Type: " + ticketType);
            System.out.println("Quantity: " + quantity);
        }
        // release tickets logic goes here.
    }
}
