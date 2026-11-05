package com.Hospital.api.modules.examination.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateMedicalTestRequest(
        @NotNull(message = "Service ID is required")
        @Positive(message = "Service ID must be a positive number")
        Integer serviceId,

        String note
) {
}