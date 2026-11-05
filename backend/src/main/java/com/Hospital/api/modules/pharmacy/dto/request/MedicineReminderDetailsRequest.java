package com.Hospital.api.modules.pharmacy.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record MedicineReminderDetailsRequest(
        @Min(value = 0, message = "Hour must be between 0 and 23")
        @Max(value = 23, message = "Hour must be between 0 and 23")
        int hour,

        @Min(value = 0, message = "Minute must be between 0 and 59")
        @Max(value = 59, message = "Minute must be between 0 and 59")
        int minute,

        @DecimalMin(value = "0.1", message = "Amount must be greater than 0")
        float amount,

        @Min(value = 0, message = "Index must be non-negative")
        int index
) {}