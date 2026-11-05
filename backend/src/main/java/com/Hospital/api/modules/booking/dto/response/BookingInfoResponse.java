package com.Hospital.api.modules.booking.dto.response;

import com.Hospital.api.modules.booking.entity.Booking;

import java.util.UUID;

public record BookingInfoResponse(
        UUID bookingId,
        String bookingCode
) {
    public static BookingInfoResponse from(Booking booking) {
        return new BookingInfoResponse(
                booking.getBookingId(),
                booking.getBookingCode()
        );
    }
}