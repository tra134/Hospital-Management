package com.Hospital.api.modules.staff.dto.request;

import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.modules.staff.entity.Doctor;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record DoctorDetailsRequest(
        @NotNull(message = "Doctor ID is required")
        UUID doctorId,
        String doctorName,
        Degree doctorDegree
) {
    public static DoctorDetailsRequest from(Doctor doctor) {
        return new DoctorDetailsRequest(
                doctor.getStaffId(),
                doctor.getFullName(),
                doctor.getDegree()
        );
    }
}
