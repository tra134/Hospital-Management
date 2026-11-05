package com.Hospital.api.dto.request.nurse;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.util.UUID;

public record UpdateDischargeDetailsRequest(
        @NotBlank(message = "Discharge summary is required")
        String dischargeSummary,

        String treatments,

        String note,

        @Future(message = "Re-examination date must be in the future")
        LocalDate reExaminationDate,

        UUID doctorId
) {
}