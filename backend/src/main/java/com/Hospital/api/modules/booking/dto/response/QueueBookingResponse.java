package com.Hospital.api.modules.booking.dto.response;

import com.Hospital.api.modules.booking.dto.response.QueueBookingItem;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;

import java.util.List;
import java.util.Optional;

public record QueueBookingResponse(
        int currentQueueNumber,
        long maxQueueNumber,
        long leftQueueNumber,
        String roomName,
        String departmentName,
        List<QueueBookingItem> queueBookingItems
) {
    public static QueueBookingResponse from(
            DoctorSchedule doctorSchedule,
            long maxQueueNumber,
            long leftQueueNumber,
            List<Booking> bookings
    ) {
        return new QueueBookingResponse(
                doctorSchedule.getQueueNumber(),
                maxQueueNumber,
                leftQueueNumber,
                Optional.ofNullable(doctorSchedule.getRoom())
                        .map(room -> room.getRoomName())
                        .orElse(null),
                Optional.ofNullable(doctorSchedule.getRoom())
                        .map(room -> room.getDepartment())
                        .map(department -> department.getDepartmentName())
                        .orElse(null),
                bookings.stream().map(QueueBookingItem::from).toList()
        );
    }
}