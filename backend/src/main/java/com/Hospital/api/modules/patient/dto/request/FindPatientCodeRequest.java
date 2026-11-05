package com.Hospital.api.modules.patient.dto.request;

import com.Hospital.api.common.constant.Gender;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record FindPatientCodeRequest(
        @NotBlank(message = "Full name is required")
        String fullName,

        @Min(value = 1900, message = "Year of birth must be after 1900")
        @Max(value = 2100, message = "Year of birth must be before 2100")
        int yearOfBirth,

        @Positive(message = "Province ID is required")
        int provinceId,

        @NotNull(message = "Gender is required")
        Gender gender
) {
}