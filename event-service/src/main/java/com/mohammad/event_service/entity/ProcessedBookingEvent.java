package com.mohammad.event_service.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "processed_booking_events",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_processed_booking_event_booking_type",
                        columnNames = {"booking_id", "event_type"}
                )
        }
)
public class ProcessedBookingEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "booking_id", nullable = false)
    private Long bookingId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private BookingEventType eventType;

    @Column(name = "processed_at", nullable = false)
    private LocalDateTime processedAt;

    public ProcessedBookingEvent() {
    }

    public ProcessedBookingEvent(Long bookingId, BookingEventType eventType, LocalDateTime processedAt) {
        this.bookingId = bookingId;
        this.eventType = eventType;
        this.processedAt = processedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public BookingEventType getEventType() {
        return eventType;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public void setEventType(BookingEventType eventType) {
        this.eventType = eventType;
    }

    public void setProcessedAt(LocalDateTime processedAt) {
        this.processedAt = processedAt;
    }
}