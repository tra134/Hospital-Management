package com.Hospital.api.modules.address.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateWardRequest(
        @NotBlank(message = "Ward name is required")
        @Size(max = 30, message = "Province name must not exceed 30 characters")
        String wardName
) {
}
