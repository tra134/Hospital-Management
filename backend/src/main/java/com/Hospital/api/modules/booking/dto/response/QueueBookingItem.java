package com.Hospital.api.modules.booking.dto.response;

import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.patient.entity.PatientProfile;

import java.util.Optional;
import java.util.UUID;

public record QueueBookingItem(
        int queueNumber,
        String fullName,
        UUID userId,
        String roomName
) {
    public static QueueBookingItem from(Booking booking) {
        PatientProfile patientProfile = booking.getPatientProfile();

        return new QueueBookingItem(
                booking.getQueueNumber(),
                Optional.ofNullable(patientProfile)
                        .map(PatientProfile::getFullName)
                        .orElse(""),
                Optional.ofNullable(patientProfile)
                        .map(profile -> profile.getAccount())
                        .map(account -> account.getUserId())
                        .orElse(null),
                Optional.ofNullable(booking.getTimeSlot())
                        .map(timeSlot -> timeSlot.getDoctorSchedule())
                        .map(schedule -> schedule.getRoom())
                        .map(room -> room.getRoomName())
                        .orElse("")
        );
    }
}