package com.Hospital.api.modules.schedule.dto.response;

import java.time.LocalDate;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;

import java.util.Optional;
import java.util.UUID;

public record DoctorScheduleItemResponse(
        UUID doctorScheduleId,
        String roomName,
        String serviceName,
        LocalDate date,
        ScheduleSession scheduleSession
) {
    public static DoctorScheduleItemResponse from(DoctorSchedule doctorSchedule) {
        return new DoctorScheduleItemResponse(
                doctorSchedule.getDoctorScheduleId(),
                Optional.ofNullable(doctorSchedule.getRoom())
                        .map(room -> room.getRoomName())
                        .orElse(null),
                Optional.ofNullable(doctorSchedule.getMedicalService())
                        .map(service -> service.getServiceName())
                        .orElse(null),
                doctorSchedule.getDate(),
                doctorSchedule.getScheduleSession()
        );
    }
}