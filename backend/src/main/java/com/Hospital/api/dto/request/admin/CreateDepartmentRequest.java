package com.Hospital.api.dto.request.admin;

import jakarta.validation.constraints.NotBlank;

public record CreateDepartmentRequest(
        @NotBlank(message = "Department name is required")
        String departmentName,

        String description
) {
}