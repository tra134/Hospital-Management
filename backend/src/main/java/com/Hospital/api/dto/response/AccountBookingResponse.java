package com.Hospital.api.dto.response;

import com.Hospital.api.dto.response.BookingItemResponse;
import com.Hospital.api.dto.request.BookingRequest;

import java.util.List;
import java.util.UUID;

public record AccountBookingResponse(
        String fullName,
        UUID patientProfileId,
        List<BookingItemResponse> bookings
) {
}
