package com.Hospital.api.modules.inpatient.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record UpdateDailyHospitalAdmissionDetailsRequest(
        @NotNull(message = "Date is required")
        @PastOrPresent(message = "Date cannot be in the future")
        LocalDate date,

        @Size(max = 2000, message = "Symptom must not exceed 2000 characters")
        String symptom,

        @Size(max = 2000, message = "Disease progression must not exceed 2000 characters")
        String diseaseProgression,

        @Size(max = 2000, message = "Diagnosis must not exceed 2000 characters")
        String diagnosis,

        @Pattern(regexp = "^\\d{2}(\\.\\d{1,2})?$", message = "Temperature must look like 36 or 36.5")
        String temperature, // optional: null = not recorded

        @Pattern(regexp = "^\\d{2,3}/\\d{2,3}$", message = "Blood pressure must look like 120/80")
        String bloodPressure, // optional: null = not recorded

        @Pattern(regexp = "^\\d{2,3}$", message = "Heart rate must be 2 or 3 digits")
        String heartRate, // optional: null = not recorded

        UUID doctorId // optional: null = keep the current treating doctor
) {
    public UpdateDailyHospitalAdmissionDetailsRequest {
        symptom = blankToNull(symptom);
        diseaseProgression = blankToNull(diseaseProgression);
        diagnosis = blankToNull(diagnosis);
        temperature = blankToNull(temperature);
        bloodPressure = blankToNull(bloodPressure);
        heartRate = blankToNull(heartRate);
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}