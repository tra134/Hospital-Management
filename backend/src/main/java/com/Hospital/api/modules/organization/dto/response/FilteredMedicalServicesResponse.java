package com.Hospital.api.modules.organization.dto.response;

import java.util.List;

public record FilteredMedicalServicesResponse(
        List<MedicalServiceResponse> medicalServices,
        int total,
        int page,
        int limit
) {
}