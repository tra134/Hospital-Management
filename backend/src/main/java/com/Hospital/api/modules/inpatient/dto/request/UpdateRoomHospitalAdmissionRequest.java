package com.Hospital.api.modules.inpatient.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record UpdateRoomHospitalAdmissionRequest(
        @NotNull(message = "Room id is required")
        @Positive(message = "Room id must be greater than 0")
        Integer roomId,

        @NotBlank(message = "Hospital admission code is required")
        @Size(max = 50, message = "Hospital admission code must not exceed 50 characters")
        @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Hospital admission code contains invalid characters")
        String hospitalAdmissionCode
) {
    public UpdateRoomHospitalAdmissionRequest {
        hospitalAdmissionCode = hospitalAdmissionCode == null ? null : hospitalAdmissionCode.trim();
    }
}