package com.mohammad.booking_service.schedule;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mohammad.booking_service.entity.OutboxEvent;
import com.mohammad.booking_service.repository.OutboxEventRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class OutboxEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxEventPublisher.class);
    private static final int MAX_RETRIES = 10;
    private static final int BATCH_SIZE = 50;

    private final OutboxEventRepository outboxEventRepository;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.rabbitmq.booking.exchange}")
    private String exchange;

    public OutboxEventPublisher(OutboxEventRepository outboxEventRepository,
                                RabbitTemplate rabbitTemplate,
                                ObjectMapper objectMapper) {
        this.outboxEventRepository = outboxEventRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelayString = "${outbox.publisher-fixed-delay-ms:5000}")
    @Transactional
    public void publishPendingEvents() {
        var page = outboxEventRepository.findPendingEventsReadyToPublish(LocalDateTime.now(), PageRequest.of(0, BATCH_SIZE));
        List<OutboxEvent> events = page.getContent();

        if (events.isEmpty()) {
            return;
        }

        log.debug("Publishing {} outbox events", events.size());

        for (OutboxEvent event : events) {
            try {
                Object payload = objectMapper.readValue(event.getPayload(), Object.class);
                rabbitTemplate.convertAndSend(exchange, event.getRoutingKey(), payload);

                event.markPublished();
                outboxEventRepository.save(event);
                log.info("Published outbox event id={} type={} routingKey={}", event.getId(), event.getEventType(), event.getRoutingKey());

            } catch (Exception ex) {
                log.error("Failed to publish outbox event id={}: {}", event.getId(), ex.getMessage());

                if (event.getRetryCount() >= MAX_RETRIES) {
                    event.markDead("Max retries exceeded: " + ex.getMessage());
                } else {
                    long backoffSeconds = Math.min(300, (long) Math.pow(2, event.getRetryCount()));
                    LocalDateTime nextAttempt = LocalDateTime.now().plusSeconds(backoffSeconds);
                    event.markFailed(ex.getMessage(), nextAttempt);
                }
                outboxEventRepository.save(event);
            }
        }
    }

}
