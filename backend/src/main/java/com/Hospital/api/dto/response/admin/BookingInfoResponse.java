package com.Hospital.api.dto.response.admin;

import com.Hospital.api.entity.Booking;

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