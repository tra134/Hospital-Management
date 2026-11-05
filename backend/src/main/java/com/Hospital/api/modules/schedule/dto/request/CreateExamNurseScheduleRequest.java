package com.Hospital.api.modules.schedule.dto.request;

import com.Hospital.api.modules.schedule.dto.request.ExamNurseScheduleItemRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record CreateExamNurseScheduleRequest(
        @NotNull(message = "Nurse ID is required")
        UUID nurseId,

        @NotEmpty(message = "At least one schedule is required")
        @Valid
        List<ExamNurseScheduleItemRequest> schedules
) {
}