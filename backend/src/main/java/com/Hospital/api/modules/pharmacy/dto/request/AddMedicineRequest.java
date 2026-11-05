package com.Hospital.api.modules.pharmacy.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AddMedicineRequest(
        @NotNull(message = "Medicine is required")
        Integer medicineId,

        @NotNull(message = "Quantity is required")
        @Positive(message = "Quantity must be greater than 0")
        Integer quantity,

        @NotNull(message = "Times per day is required")
        @Positive(message = "Times per day must be greater than 0")
        @Max(value = 4, message = "Times per day cannot exceed 4")
        Integer timesPerDay,

        @NotNull(message = "Number of days is required")
        @Positive(message = "Number of days must be greater than 0")
        @Max(value = 90, message = "Number of days cannot exceed 90")
        Integer days,

        @NotNull(message = "Quantity per time is required")
        @DecimalMin(value = "0.0", inclusive = false, message = "Quantity per time must be greater than 0")
        @Digits(integer = 3, fraction = 2, message = "Quantity per time has too many digits")
        BigDecimal quantityPerTime,

        boolean morning,
        boolean noon,
        boolean afternoon,
        boolean evening,

        @Size(max = 500, message = "Note must not exceed 500 characters")
        String note
) {
    public AddMedicineRequest {
        note = note == null ? null : note.trim();
    }

    @JsonIgnore
    @AssertTrue(message = "Select at least one time of day, matching times per day")
    public boolean isScheduleConsistent() {
        if (timesPerDay == null) return true;
        int selected = (morning ? 1 : 0) + (noon ? 1 : 0)
                + (afternoon ? 1 : 0) + (evening ? 1 : 0);
        return selected > 0 && selected == timesPerDay;
    }
}