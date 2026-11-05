package com.Hospital.api.modules.patient.dto.response;

import com.Hospital.api.modules.patient.dto.response.PatientResponse;
import java.util.List;

public record FilteredPatientsResponse(
        List<PatientResponse> patients,
        int total,
        int page,
        int limit
) {
}
