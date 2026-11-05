package com.Hospital.api.modules.schedule.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreateInpatientNurseScheduleRequest(
        @NotNull(message = "Nurse ID is required")
        UUID nurseId,

        @NotNull(message = "Room ID is required")
        Integer roomId,

        List<LocalDate> morning,
        List<LocalDate> afternoon,
        List<LocalDate> evening,
        List<LocalDate> night
) {
}