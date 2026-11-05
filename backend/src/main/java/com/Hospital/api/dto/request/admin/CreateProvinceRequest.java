package com.Hospital.api.dto.request.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateProvinceRequest(
        @NotBlank(message = "Province name is required")
        @Size(max = 30, message = "Province name must not exceed 30 characters")
        String provinceName
) {
}