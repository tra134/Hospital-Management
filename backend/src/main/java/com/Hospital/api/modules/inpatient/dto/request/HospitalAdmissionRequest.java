package com.Hospital.api.modules.inpatient.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record HospitalAdmissionRequest(
        @NotNull(message = "Admission date is required")
        @PastOrPresent(message = "Admission date cannot be in the future")
        LocalDate admissionDate,

        @NotBlank(message = "Diagnosis is required")
        @Size(max = 2000, message = "Diagnosis must not exceed 2000 characters")
        String diagnosis,

        @NotBlank(message = "Symptom is required")
        @Size(max = 2000, message = "Symptom must not exceed 2000 characters")
        String symptom,

        @Size(max = 2000, message = "Underlying disease must not exceed 2000 characters")
        String underlyingDisease,

        @Size(max = 2000, message = "History of allergy must not exceed 2000 characters")
        String historyOfAllergy
) {
    public HospitalAdmissionRequest {
        diagnosis = diagnosis == null ? null : diagnosis.trim();
        symptom = symptom == null ? null : symptom.trim();
        underlyingDisease = underlyingDisease == null ? null : underlyingDisease.trim();
        historyOfAllergy = historyOfAllergy == null ? null : historyOfAllergy.trim();
    }
}