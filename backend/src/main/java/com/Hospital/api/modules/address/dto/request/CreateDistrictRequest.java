package com.Hospital.api.modules.address.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CreateDistrictRequest(
        @NotBlank(message = "District name is required")
        String districtName
) {
}