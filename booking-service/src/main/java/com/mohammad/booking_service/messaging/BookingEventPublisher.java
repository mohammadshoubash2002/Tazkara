package com.mohammad.booking_service.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class BookingEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbitmq.booking.exchange}")
    private String bookingExchange;

    @Value("${app.rabbitmq.payment.exchange}")
    private String paymentExchange;

    @Value("${app.rabbitmq.booking-created-routing-key}")
    private String bookingCreatedRoutingKey;

    @Value("${app.rabbitmq.booking-cancelled-routing-key}")
    private String bookingCancelledRoutingKey;

    @Value("${app.rabbitmq.payment-completed-routing-key}")
    private String paymentCompletedRoutingKey;

    public BookingEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishBookingCreated(BookingCreatedEvent event) {
        rabbitTemplate.convertAndSend(bookingExchange, bookingCreatedRoutingKey, event);
    }

    public void publishBookingCancelled(BookingCancelledEvent event) {
        rabbitTemplate.convertAndSend(bookingExchange, bookingCancelledRoutingKey, event);
    }

    public void publishPaymentCompleted(PaymentCompletedEvent event) {
        rabbitTemplate.convertAndSend(paymentExchange, paymentCompletedRoutingKey, event);
    }
}
