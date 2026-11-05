package com.Hospital.api.modules.inpatient.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateTreatmentMedicineRequest(
        @NotNull(message = "Medicine is required")
        Integer medicineId,

        @Size(max = 500, message = "Note must not exceed 500 characters")
        String note,

        @NotNull(message = "Quantity per time is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Quantity per time must be greater than 0")
        @Digits(integer = 3, fraction = 2, message = "Quantity per time has too many digits")
        BigDecimal quantityPerTime,

        boolean morning,
        boolean afternoon,
        boolean evening,
        boolean night,

        @NotNull(message = "Date is required")
        @PastOrPresent(message = "Date cannot be in the future")
        LocalDate date
) {
    public CreateTreatmentMedicineRequest {
        note = note == null ? null : note.trim();
    }

    @JsonIgnore
    @AssertTrue(message = "Select at least one time of day")
    public boolean isScheduleSelected() {
        return morning || afternoon || evening || night;
    }
}