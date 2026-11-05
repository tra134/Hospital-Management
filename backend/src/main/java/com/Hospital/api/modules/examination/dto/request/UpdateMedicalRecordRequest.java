package com.Hospital.api.modules.examination.dto.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateMedicalRecordRequest(
        @NotBlank(message = "Symptom is required")
        @Size(max = 2000, message = "Symptom must not exceed 2000 characters")
        String symptom,

        @NotBlank(message = "Diagnosis is required")
        @Size(max = 2000, message = "Diagnosis must not exceed 2000 characters")
        String diagnosis,

        @FutureOrPresent(message = "Re-examination date cannot be in the past")
        LocalDate dateOfReExamination // optional: null = no re-examination scheduled
) {
    public UpdateMedicalRecordRequest {
        symptom = symptom == null ? null : symptom.trim();
        diagnosis = diagnosis == null ? null : diagnosis.trim();
    }
}