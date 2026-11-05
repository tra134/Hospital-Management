package com.Hospital.api.modules.booking.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record NurseCreateBookingRequest(
        @NotNull(message = "Patient profile ID is required")
        UUID patientProfileId,

        @NotNull(message = "Doctor schedule ID is required")
        UUID doctorScheduleId
) {
}