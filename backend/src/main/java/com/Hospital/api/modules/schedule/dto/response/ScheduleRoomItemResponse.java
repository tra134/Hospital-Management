package com.Hospital.api.modules.schedule.dto.response;

import com.Hospital.api.modules.schedule.constant.ScheduleType;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;

import java.util.Optional;
import java.util.UUID;

public record ScheduleRoomItemResponse(
        UUID doctorScheduleId,
        int slot,
        Doctor doctor,
        long numberOfBookings,
        ScheduleType scheduleType
) {
    public static ScheduleRoomItemResponse from(DoctorSchedule schedule,
                                                long numberOfBookings) {
        return new ScheduleRoomItemResponse(
                Optional.ofNullable(schedule)
                        .map(DoctorSchedule::getDoctorScheduleId)
                        .orElse(null),
                Optional.ofNullable(schedule)
                        .map(DoctorSchedule::getSlot)
                        .orElse(0),
                Optional.ofNullable(schedule)
                        .map(DoctorSchedule::getDoctor)
                        .orElse(null),
                numberOfBookings,
                Optional.ofNullable(schedule)
                        .map(DoctorSchedule::getScheduleType)
                        .orElse(ScheduleType.EXAMINATION)
        );
    }
}
