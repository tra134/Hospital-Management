package com.Hospital.api.dto.response.doctor;

import lombok.Builder;

import java.util.List;
import java.util.Date;

@Builder
public record InvalidDateResponse(
        List<Date> invalidDates
) {
}
