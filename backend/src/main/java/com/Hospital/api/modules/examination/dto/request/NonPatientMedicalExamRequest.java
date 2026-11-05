package com.Hospital.api.modules.examination.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record NonPatientMedicalExamRequest(
        @NotBlank(message = "Booking code is required")
        @Size(max = 50, message = "Booking code must not exceed 50 characters")
        @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Booking code contains invalid characters")
        String bookingCode,

        @Pattern(regexp = "^\\d{9}$|^\\d{12}$", message = "Identity number must be 9 or 12 digits")
        String identityNumber, // optional: null = not provided

        @NotNull(message = "Room id is required")
        @Positive(message = "Room id must be greater than 0")
        Integer roomId
) {
    public NonPatientMedicalExamRequest {
        bookingCode = bookingCode == null ? null : bookingCode.trim();
        identityNumber = (identityNumber == null || identityNumber.isBlank())
                ? null
                : identityNumber.trim();
    }
}