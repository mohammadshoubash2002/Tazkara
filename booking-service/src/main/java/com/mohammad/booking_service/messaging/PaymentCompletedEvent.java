package com.mohammad.booking_service.messaging;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PaymentCompletedEvent {

    private Long bookingId;
    private String bookingReference;
    private Long eventId;
    private Long userId;
    private Long paymentId;
    private BigDecimal amount;
    private String paymentMethod;
    private LocalDateTime paidAt;

    public PaymentCompletedEvent() {
    }

    public PaymentCompletedEvent(
            Long bookingId,
            String bookingReference,
            Long eventId,
            Long userId,
            Long paymentId,
            BigDecimal amount,
            String paymentMethod,
            LocalDateTime paidAt
    ) {
        this.bookingId = bookingId;
        this.bookingReference = bookingReference;
        this.eventId = eventId;
        this.userId = userId;
        this.paymentId = paymentId;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.paidAt = paidAt;
    }

    public Long getBookingId() {
        return bookingId;
    }

    public String getBookingReference() {
        return bookingReference;
    }

    public Long getEventId() {
        return eventId;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }
}