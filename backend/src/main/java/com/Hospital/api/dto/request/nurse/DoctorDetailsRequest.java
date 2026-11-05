package com.Hospital.api.dto.request.nurse;

import com.Hospital.api.constant.Degree;
import com.Hospital.api.entity.Doctor;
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
