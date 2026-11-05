package com.Hospital.api.modules.staff.dto.response;

import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.modules.staff.entity.Doctor;

import java.util.Optional;
import java.util.UUID;

public record HeadDoctorResponse(
        UUID doctorId,
        String doctorName,
        Degree doctorDegree,
        String avatar,
        String departmentName
) {
    public static HeadDoctorResponse from(Doctor doctor) {
        return new HeadDoctorResponse(
                doctor.getStaffId(),
                doctor.getFullName(),
                doctor.getDegree(),
                doctor.getAvatar(),
                Optional.ofNullable(doctor.getDepartment())
                        .map(department -> department.getDepartmentName())
                        .orElse(null)
        );
    }
}