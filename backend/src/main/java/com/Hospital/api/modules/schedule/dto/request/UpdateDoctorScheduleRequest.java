package com.Hospital.api.modules.schedule.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;
import java.util.Date;
import java.util.UUID;

public record UpdateDoctorScheduleRequest(
        @NotNull(message = "Doctor ID is required")
        UUID doctorId,

        @Positive(message = "Slot per hour must be greater than 0")
        Integer slotPerHour,

        @NotNull(message = "Schedule date is required")
        LocalDate date
) {
}