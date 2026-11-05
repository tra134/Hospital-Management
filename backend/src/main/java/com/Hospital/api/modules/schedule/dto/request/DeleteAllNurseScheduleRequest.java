package com.Hospital.api.modules.schedule.dto.request;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

public record DeleteAllNurseScheduleRequest(
        @NotEmpty(message = "At least one schedule ID is required")
        List<UUID> scheduleIds
) {
}