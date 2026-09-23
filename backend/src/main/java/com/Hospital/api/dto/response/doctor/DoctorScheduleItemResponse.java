package com.Hospital.api.dto.response.doctor;

import com.Hospital.api.constant.ScheduleSession;
import com.Hospital.api.entity.DoctorSchedule;

import java.util.Date;
import java.util.Optional;
import java.util.UUID;

public record DoctorScheduleItemResponse(
        UUID doctorScheduleId,
        String roomName,
        String serviceName,
        Date date,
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