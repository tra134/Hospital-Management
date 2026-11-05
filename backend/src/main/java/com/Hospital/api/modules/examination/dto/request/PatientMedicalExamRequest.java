package com.Hospital.api.modules.examination.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PatientMedicalExamRequest(
        @NotBlank(message = "Booking code is required")
        @Size(max = 50, message = "Booking code must not exceed 50 characters")
        @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Booking code contains invalid characters")
        String bookingCode,

        @NotNull(message = "Room id is required")
        @Positive(message = "Room id must be greater than 0")
        Integer roomId
) {
    public PatientMedicalExamRequest {
        bookingCode = bookingCode == null ? null : bookingCode.trim();
    }
}