package com.Hospital.api.modules.organization.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CreateDepartmentRequest(
        @NotBlank(message = "Department name is required")
        String departmentName,

        String description
) {
}