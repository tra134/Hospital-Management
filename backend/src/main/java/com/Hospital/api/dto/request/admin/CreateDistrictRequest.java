package com.Hospital.api.dto.request.admin;

import jakarta.validation.constraints.NotBlank;

public record CreateDistrictRequest(
        @NotBlank(message = "District name is required")
        String districtName
) {
}