package com.Hospital.api.modules.examination.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AcceptMedicalTestsRequest(
        @NotNull(message = "Medical test ID is required")
        UUID medicalTestId
) {
}