package com.mohammad.booking_service.messaging;

import java.util.Map;

public class BookingCancelledEvent {

    private Long bookingId;
    private Long eventId;
    private Long userId;
    private Map<String, Integer> ticketTypes;

    public BookingCancelledEvent() {
    }

    public BookingCancelledEvent(Long bookingId, Long eventId, Long userId, Map<String, Integer> ticketTypes) {
        this.bookingId = bookingId;
        this.eventId = eventId;
        this.userId = userId;
        this.ticketTypes = ticketTypes;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Map<String, Integer> getTicketTypes() {
        return ticketTypes;
    }

    public void setTicketTypes(Map<String, Integer> ticketTypes) {
        this.ticketTypes = ticketTypes;
    }
}
