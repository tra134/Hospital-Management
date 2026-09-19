package com.Hospital.api.dto.request.admin;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public record UpdateDepartmentRequest(
        @NotBlank(message = "Department name is required")
        String departmentName,

        @NotBlank(message = "Description is required")
        String description,

        UUID headDoctorId,
        UUID headNurseId
) {
}