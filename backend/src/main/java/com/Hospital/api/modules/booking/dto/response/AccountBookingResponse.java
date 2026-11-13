package com.Hospital.api.modules.booking.dto.response;


import java.util.List;
import java.util.UUID;

public record AccountBookingResponse(
        String fullName,
        UUID patientProfileId,
        List<BookingItemResponse> bookings
) {
}
