package com.Hospital.api.dto.response.admin;

import java.util.List;

public record FilteredActiveDoctorsResponse(
        List<ActiveDoctorResponse> doctors,
        long total,
        int page,
        int limit
) {
}
