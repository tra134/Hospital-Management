package com.Hospital.api.dto.response.doctor;

import lombok.Builder;

import java.time.LocalDate;
import java.util.List;

@Builder
public record InvalidDateResponse(
        List<LocalDate> mornings,
        List<LocalDate> afternoons,
        List<LocalDate> evenings,
        List<LocalDate> nights
) {
}
