package com.Hospital.api.dto.response.admin;

import java.util.List;

public record FilteredPatientsResponse(
        List<PatientResponse> pattients,
        int total,
        int page,
        int limit
) {
}
