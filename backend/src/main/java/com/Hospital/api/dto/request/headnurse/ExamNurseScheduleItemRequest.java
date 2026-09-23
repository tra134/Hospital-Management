package com.Hospital.api.dto.request.headnurse;

import com.Hospital.api.constant.ScheduleSession;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ExamNurseScheduleItemRequest(
        @Min(value = 1, message = "Day of week must be between 1 and 7")
        @Max(value = 7, message = "Day of week must be between 1 and 7")
        int dayOfWeek,

        @NotNull(message = "Schedule session is required")
        ScheduleSession session
) {
}