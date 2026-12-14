package com.mohammad.event_service.messaging;

import com.mohammad.event_service.service.BookingEventInventoryService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentCompletedConsumer {
    private final BookingEventInventoryService bookingEventInventoryService;

    public PaymentCompletedConsumer(BookingEventInventoryService bookingEventInventoryService) {
        this.bookingEventInventoryService = bookingEventInventoryService;
    }

    @RabbitListener(queues = "${app.rabbitmq.payment-completed-queue}")
    public void handlePaymentCompleted(com.mohammad.event_service.messaging.PaymentCompletedEvent event) {
        System.out.println("=".repeat(20));
        System.out.println("Payment completed");
        System.out.println("=".repeat(20));

        bookingEventInventoryService.handlePaymentCompleted(event);
    }

}
