package com.Hospital.api.modules.pharmacy.dto.request;

import com.Hospital.api.modules.pharmacy.constant.MedicineUnit;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record CreateMedicineRequest(
        @NotBlank(message = "Medicine name is required")
        String medicineName,

        @NotNull(message = "Medicine price is required")
        @PositiveOrZero(message = "Medicine price cannot be negative")
        Double price,

        @NotNull(message = "Medicine quantity is required")
        @PositiveOrZero(message = "Medicine quantity cannot be negative")
        Integer quantity,

        @NotNull(message = "Unit is required")
        MedicineUnit unit
) {
}