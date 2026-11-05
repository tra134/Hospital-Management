package com.Hospital.api.modules.pharmacy.dto.request;

import com.Hospital.api.modules.pharmacy.dto.request.MedicineReminderDetailsRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record MedicineReminderRequest(
        @NotNull(message = "Patient profile ID is required")
        UUID patientProfileId,

        @NotNull(message = "Prescription item ID is required")
        UUID prescriptionItemId,

        @NotNull(message = "Start date is required")
        LocalDate startDate,

        @DecimalMin(value = "0.1", message = "Amount must be greater than 0")
        float amount,

        @NotEmpty(message = "Reminder details cannot be empty")
        @Valid
        List<MedicineReminderDetailsRequest> details
) {
    /*use empty objects for normal empty states, and throw exceptions for actual violations
    Using exception handling as a counter to routine null returns makes code slow
    */
    public MedicineReminderRequest {
        if (details == null) {
            details = List.of();
        }
    }
}