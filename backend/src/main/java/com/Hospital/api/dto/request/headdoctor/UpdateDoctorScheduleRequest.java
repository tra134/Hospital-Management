package com.Hospital.api.dto.request.headdoctor;

import jakarta.validation.constraints.NotNull;

import java.util.Date;
import java.util.UUID;

public record UpdateDoctorScheduleRequest(
        @NotNull(message = "Doctor ID is required")
        UUID staffId,
        Integer slotPerHour,
        @NotNull(message = "Schedule date is required")
        Date date
) {
}
