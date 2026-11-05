package com.Hospital.api.modules.schedule.dto.request;

import com.Hospital.api.modules.schedule.constant.ScheduleType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.UUID;

public record CreateDoctorScheduleRequest(
        @NotNull(message = "Doctor ID is required")
        UUID doctorId,

        @NotNull(message = "Medical Service ID is required")
        Integer medicalServiceId,

        @NotNull(message = "Room ID is required")
        Integer roomId,

        @NotNull(message = "Slot is required")
        @Positive(message = "Slot per time slot must be greater than 0")
        Integer slotPerTimeSlot,

        @NotNull(message = "Schedule type is required")
        ScheduleType scheduleType,

        List<LocalDate> morningDates,
        List<LocalDate> afternoonDates,
        List<LocalDate> eveningDates,
        List<LocalDate> nightDates
) {
}