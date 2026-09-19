package com.Hospital.api.dto.response.admin;

import com.Hospital.api.dto.response.MedicalServiceResponse;

import java.util.List;

public record FilteredMedicalServicesResponse(
        List<MedicalServiceResponse> medicalServices,
        int total,
        int page,
        int limit
) {
}