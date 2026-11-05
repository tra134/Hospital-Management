package com.Hospital.api.modules.schedule.dto.response;

import java.time.LocalDate;
import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;

import java.util.Optional;
import java.util.UUID;

public record NurseDoctorScheduleItemResponse(
        UUID doctorScheduleId,
        LocalDate date,
        ScheduleSession scheduleSession,
        String roomName,
        String departmentName,
        UUID doctorId,
        String doctorName,
        Degree doctorDegree
) {
    public static NurseDoctorScheduleItemResponse from(DoctorSchedule doctorSchedule) {
        return new NurseDoctorScheduleItemResponse(
                doctorSchedule.getDoctorScheduleId(),
                doctorSchedule.getDate(),
                doctorSchedule.getScheduleSession(),
                Optional.ofNullable(doctorSchedule.getRoom())
                        .map(room -> room.getRoomName())
                        .orElse(null),
                Optional.ofNullable(doctorSchedule.getRoom())
                        .map(room -> room.getDepartment())
                        .map(department -> department.getDepartmentName())
                        .orElse(null),
                Optional.ofNullable(doctorSchedule.getDoctor())
                        .map(doctor -> doctor.getStaffId())
                        .orElse(null),
                Optional.ofNullable(doctorSchedule.getDoctor())
                        .map(doctor -> doctor.getFullName())
                        .orElse(null),
                Optional.ofNullable(doctorSchedule.getDoctor())
                        .map(doctor -> doctor.getDegree())
                        .orElse(null)
        );
    }
}