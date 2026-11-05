package com.Hospital.api.modules.staff.dto.response;

import com.Hospital.api.modules.staff.dto.response.ActiveDoctorResponse;
import java.util.List;

public record FilteredActiveDoctorsResponse(
        List<ActiveDoctorResponse> doctors,
        long total,
        int page,
        int limit
) {
}
