package com.Hospital.api.modules.inpatient.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateDepartmentTransferRequest(
        @NotNull(message = "Hospital admission id is required")
        UUID hospitalAdmissionId,

        @NotNull(message = "Target department id is required")
        @Positive(message = "Target department id must be greater than 0")
        Integer toDepartmentId,

        @NotBlank(message = "Reason is required")
        @Size(max = 1000, message = "Reason must not exceed 1000 characters")
        String reason
) {
}
