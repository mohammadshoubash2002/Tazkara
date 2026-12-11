package com.mohammad.booking_service.messaging;

public class BookingCancelledEvent {

    private Long bookingId;
    private Long eventId;
    private Long userId;
    private Integer quantity;

    public BookingCancelledEvent() {
    }

    public BookingCancelledEvent(Long bookingId, Long eventId, Long userId, Integer quantity) {
        this.bookingId = bookingId;
        this.eventId = eventId;
        this.userId = userId;
        this.quantity = quantity;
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

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
