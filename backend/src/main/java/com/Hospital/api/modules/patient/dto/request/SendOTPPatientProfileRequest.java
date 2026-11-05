package com.Hospital.api.modules.patient.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.UUID;

public record SendOTPPatientProfileRequest(
        @NotNull(message = "Patient profile ID is required")
        UUID patientProfileId,

        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = "^(0|\\+84)[0-9]{9}$", message = "Invalid phone number format")
        String phoneNumber
) {}