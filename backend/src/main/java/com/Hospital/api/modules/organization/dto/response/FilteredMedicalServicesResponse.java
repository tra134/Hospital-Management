package com.Hospital.api.modules.organization.dto.response;

import com.Hospital.api.modules.organization.dto.response.MedicalServiceResponse;

import java.util.List;

public record FilteredMedicalServicesResponse(
        List<MedicalServiceResponse> medicalServices,
        int total,
        int page,
        int limit
) {
}