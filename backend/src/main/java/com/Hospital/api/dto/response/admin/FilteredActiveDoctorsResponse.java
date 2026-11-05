package com.Hospital.api.dto.response.admin;

import com.Hospital.api.dto.response.admin.ActiveDoctorResponse;
import java.util.List;

public record FilteredActiveDoctorsResponse(
        List<ActiveDoctorResponse> doctors,
        long total,
        int page,
        int limit
) {
}
