package com.Hospital.api.modules.booking.dto.response;

import java.time.LocalDate;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;

import java.util.UUID;

public record BookingItemResponse(
        UUID bookingID,
        String departmentName,
        String doctorName,
        LocalDate date,
        int queueNumber,
        boolean status,
        boolean cancelled
) {
    public static BookingItemResponse from(Booking booking) {
        DoctorSchedule schedule = booking.getTimeSlot().getDoctorSchedule();
        Doctor doctor = schedule.getDoctor();

        return new BookingItemResponse(
                booking.getBookingId(),
                doctor != null && doctor.getDepartment() != null ? doctor.getDepartment().getDepartmentName() : null,
                doctor != null ? doctor.getFullName() : null,
                schedule.getDate(),
                booking.getQueueNumber(),
                !booking.isCancelled(),
                booking.isCancelled()
        );
    }
}
