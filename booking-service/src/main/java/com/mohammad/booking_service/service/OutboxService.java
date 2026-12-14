package com.mohammad.booking_service.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mohammad.booking_service.entity.OutboxEvent;
import com.mohammad.booking_service.repository.OutboxEventRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class OutboxService {
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    public OutboxService(OutboxEventRepository outboxEventRepository, ObjectMapper objectMapper) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void saveEvent(String aggregateType, Long aggregateId, String eventType, String routingKey, Object payload) {
        try {
            String jsonPayload = objectMapper.writeValueAsString(payload);
            OutboxEvent outboxEvent = new OutboxEvent(aggregateType, aggregateId, eventType, routingKey, jsonPayload);
            outboxEventRepository.save(outboxEvent);
        } catch (JsonProcessingException ex) {
            throw new RuntimeException("Failed to serialize outbox event: " + eventType, ex);
        }
    }
}
