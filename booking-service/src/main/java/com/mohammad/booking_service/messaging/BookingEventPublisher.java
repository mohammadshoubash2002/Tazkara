package com.mohammad.booking_service.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class BookingEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.booking-created-routing-key}")
    private String bookingCreatedRoutingKey;

    @Value("${app.rabbitmq.booking-cancelled-routing-key}")
    private String bookingCancelledRoutingKey;

    public BookingEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishBookingCreated(BookingCreatedEvent event) {
        rabbitTemplate.convertAndSend(exchange, bookingCreatedRoutingKey, event);
    }

    public void publishBookingCancelled(BookingCancelledEvent event) {
        rabbitTemplate.convertAndSend(exchange, bookingCancelledRoutingKey, event);
    }
}
