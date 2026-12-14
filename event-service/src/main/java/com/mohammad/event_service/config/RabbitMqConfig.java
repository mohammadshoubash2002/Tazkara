package com.mohammad.event_service.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.dead-letter-exchange}")
    private String deadLetterExchange;

    @Value("${app.rabbitmq.booking-created-queue}")
    private String bookingCreatedQueue;

    @Value("${app.rabbitmq.booking-created-routing-key}")
    private String bookingCreatedRoutingKey;

    @Value("${app.rabbitmq.booking-cancelled-queue}")
    private String bookingCancelledQueue;

    @Value("${app.rabbitmq.booking-cancelled-routing-key}")
    private String bookingCancelledRoutingKey;

    @Value("${app.rabbitmq.payment-completed-queue}")
    private String paymentCompletedQueue;

    @Value("${app.rabbitmq.payment-completed-routing-key}")
    private String paymentCompletedRoutingKey;

    // exchanges

    @Bean
    public DirectExchange bookingExchange() {
        return new DirectExchange(exchange);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(deadLetterExchange);
    }

    // queues

    @Bean
    public Queue bookingCreatedQueue() {
        return QueueBuilder.durable(bookingCreatedQueue)
                .withArgument("x-dead-letter-exchange", "booking.dlx")
                .withArgument("x-dead-letter-routing-key", "booking.created.dlq")
                .build();
    }

    @Bean
    public Queue bookingCancelledQueue() {
        return QueueBuilder.durable(bookingCancelledQueue)
                .withArgument("x-dead-letter-exchange", "booking.dlx")
                .withArgument("x-dead-letter-routing-key", "booking.cancelled.dlq")
                .build();
    }

    @Bean
    public Queue paymentCompletedQueue() {
        return QueueBuilder.durable(paymentCompletedQueue)
                .withArgument("x-dead-letter-exchange", "booking.dlx")
                .withArgument("x-dead-letter-routing-key", "payment.completed.dlq")
                .build();
    }

    // dead letter queues

    @Bean
    public Queue bookingCreatedDlq() {
        return QueueBuilder.durable("booking.created.dlq").build();
    }

    @Bean
    public Queue bookingCancelledDlq() {
        return QueueBuilder.durable("booking.cancelled.dlq").build();
    }

    @Bean
    public Queue paymentCompletedDlq() {
        return QueueBuilder.durable("payment.completed.dlq").build();
    }

    // bindings

    @Bean
    public Binding bookingCreatedBinding() {
        return BindingBuilder
                .bind(bookingCreatedQueue())
                .to(bookingExchange())
                .with(bookingCreatedRoutingKey);
    }

    @Bean
    public Binding bookingCancelledBinding() {
        return BindingBuilder
                .bind(bookingCancelledQueue())
                .to(bookingExchange())
                .with(bookingCancelledRoutingKey);
    }

    @Bean
    public Binding paymentCompletedBinding() {
        return BindingBuilder
                .bind(paymentCompletedQueue())
                .to(bookingExchange())
                .with(paymentCompletedRoutingKey);
    }

    @Bean
    public Binding bookingCreatedDlqBinding() {
        return BindingBuilder
                .bind(bookingCreatedDlq())
                .to(deadLetterExchange())
                .with("booking.created.dlq");
    }

    @Bean
    public Binding bookingCancelledDlqBinding() {
        return BindingBuilder
                .bind(bookingCancelledDlq())
                .to(deadLetterExchange())
                .with("booking.cancelled.dlq");
    }

    @Bean
    public Binding paymentCompletedDlqBinding() {
        return BindingBuilder
                .bind(paymentCompletedDlq())
                .to(deadLetterExchange())
                .with("payment.completed.dlq");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}