package com.Hospital.api.dto.response;

import com.Hospital.api.entity.Booking;

import java.util.Date;
import java.util.Optional;
import java.util.UUID;

public record BookingItemResponse(
        UUID bookingID,
        String departmentName,
        String doctorName,
        Date date,
        int queueNumber,
        boolean status,
        boolean cancelled
) {
    public static BookingItemResponse from (Booking booking){
        DoctorSchedule schedule = booking.getTimeSlot().getDoctorSchedule();
        Doctor doctor = schedule.getDoctor();

        return new BookingItemResponse(
                booking.getBookingId(),
                Optional.ofNullable(doctor)
        )
    }
}
