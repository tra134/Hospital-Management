package com.Hospital.api.modules.patient.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record CreatePatientProfileRequest(
        @NotBlank(message = "Full name is required")
        String fullName,

        @NotBlank(message = "Phone number is required")
        String phoneNumber,

        @NotNull(message = "Date of birth is required")
        LocalDate dateOfBirth,

        @NotNull(message = "Gender is required")
        Integer gender, // <--- Use the Enum directly

        @NotNull(message = "Ward ID is required")
        Integer wardId,

        @NotBlank(message = "Street name is required")
        String streetName,

        String email,
        String identityNumber,
        Integer nationId
) {
}