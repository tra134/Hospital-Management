package com.Hospital.api.modules.schedule.dto.response;

import java.time.LocalDate;
import java.util.List;


public record DateHasInpatientScheduleResponse(
        List<LocalDate> morning,
        List<LocalDate> afternoon,
        List<LocalDate> evening,
        List<LocalDate> night
) {
}