package com.Hospital.api.dto.response;

import com.Hospital.api.constant.ServiceType;
import com.Hospital.api.entity.MedicalService;

import java.util.Optional;

public record MedicalServiceResponse(
        int serviceId,
        String serviceName,
        String description,
        ServiceType serviceType,
        double price,
        String departmentName
) {
    public static MedicalServiceResponse from(MedicalService medicalService) {
        return new MedicalServiceResponse(
                medicalService.getServiceId(),
                medicalService.getServiceName(),
                medicalService.getDescription(),
                medicalService.getServiceType(),
                medicalService.getPrice(),
                Optional.ofNullable(medicalService.getDepartment())
                        .map(department -> department.getDepartmentName())
                        .orElse(null)
        );
    }
}