package com.Hospital.api.dto.response.headnurse;

import java.time.LocalDate;
import java.util.List;


public record DateHasInpatientScheduleResponse(
        List<LocalDate> morning,
        List<LocalDate> afternoon,
        List<LocalDate> evening,
        List<LocalDate> night
) {
}