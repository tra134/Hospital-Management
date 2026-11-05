package com.Hospital.api.dto.response.admin;

import com.Hospital.api.dto.response.admin.PatientResponse;
import java.util.List;

public record FilteredPatientsResponse(
        List<PatientResponse> patients,
        int total,
        int page,
        int limit
) {
}
