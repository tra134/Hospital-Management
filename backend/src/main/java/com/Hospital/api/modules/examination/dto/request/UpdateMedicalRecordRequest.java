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
        LocalDate dateOfReExamination, // optional: null = no re-examination scheduled

        @Size(max = 10, message = "ICD-10 code must not exceed 10 characters")
        String icd10Code // optional
) {
    public UpdateMedicalRecordRequest {
        symptom = symptom == null ? null : symptom.trim();
        diagnosis = diagnosis == null ? null : diagnosis.trim();
        icd10Code = icd10Code == null || icd10Code.isBlank() ? null : icd10Code.trim();
    }
}