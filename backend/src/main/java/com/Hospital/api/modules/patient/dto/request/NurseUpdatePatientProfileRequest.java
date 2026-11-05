package com.Hospital.api.modules.patient.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.UUID;

public record NurseUpdatePatientProfileRequest(
        @NotNull(message = "Patient profile ID is required")
        UUID patientProfileId,
        @NotBlank(message = "Identity number is required")
        @Pattern(regexp = "^\\d{9}$|^\\d{12}$", message = "Identity number must be 9 or 12 digits")
        String identityNumber
) {
    public NurseUpdatePatientProfileRequest {
        identityNumber = identityNumber == null ? null : identityNumber.trim();
    }
}