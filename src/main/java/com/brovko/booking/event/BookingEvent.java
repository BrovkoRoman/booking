package com.brovko.booking.event;

import com.brovko.booking.model.Booking;

import java.time.LocalDateTime;

public record BookingEvent(
    String eventType,
    Long bookingId,
    Long roomId,
    Long userId,
    LocalDateTime startTime,
    LocalDateTime endTime,
    LocalDateTime timestamp
) {
    public static BookingEvent created(Booking booking) {
        return new BookingEvent(
            "BOOKING_CREATED",
            booking.getId(),
            booking.getRoom().getId(),
            booking.getUserId(),
            booking.getStartTime(),
            booking.getEndTime(),
            LocalDateTime.now()
        );
    }

    public static BookingEvent cancelled(Booking booking) {
        return new BookingEvent(
            "BOOKING_CANCELLED",
            booking.getId(),
            booking.getRoom().getId(),
            booking.getUserId(),
            booking.getStartTime(),
            booking.getEndTime(),
            LocalDateTime.now()
        );
    }

    public static BookingEvent moved(Booking booking) {
        return new BookingEvent(
            "BOOKING_MOVED",
            booking.getId(),
            booking.getRoom().getId(),
            booking.getUserId(),
            booking.getStartTime(),
            booking.getEndTime(),
            LocalDateTime.now()
        );
    }
}
