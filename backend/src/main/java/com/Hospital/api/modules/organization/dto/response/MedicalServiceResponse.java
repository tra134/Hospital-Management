package com.Hospital.api.modules.organization.dto.response;

import com.Hospital.api.modules.organization.constant.ServiceType;
import com.Hospital.api.modules.organization.entity.MedicalService;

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