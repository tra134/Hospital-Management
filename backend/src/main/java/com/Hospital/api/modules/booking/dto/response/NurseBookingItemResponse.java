package com.Hospital.api.modules.booking.dto.response;

import com.Hospital.api.modules.patient.dto.response.PatientProfileItemResponse;
import com.Hospital.api.modules.booking.entity.Booking;

import java.util.UUID;

public record NurseBookingItemResponse(
        UUID bookingId,
        String bookingCode,
        PatientProfileItemResponse patientProfile,
        int queueNumber
) {
    public static NurseBookingItemResponse from(Booking booking) {
        return new NurseBookingItemResponse(
                booking.getBookingId(),
                booking.getBookingCode(),
                PatientProfileItemResponse.from(booking.getPatientProfile()), // adjust if still a constructor call
                booking.getQueueNumber()
        );
    }
}