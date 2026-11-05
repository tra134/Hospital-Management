package com.Hospital.api.modules.staff.dto.response;

import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.organization.entity.MedicalService;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record ActiveDoctorResponse(
        UUID staffId,
        String fullName,
        String phoneNumber,
        String departmentName,
        List<String> medicalServiceNames,
        String email
) {
    public static ActiveDoctorResponse from(Doctor doctor) {
        return new ActiveDoctorResponse(
                doctor.getStaffId(),
                doctor.getFullName(),
                doctor.getPhoneNumber(),
                Optional.ofNullable(doctor.getDepartment())
                        .map(department -> department.getDepartmentName())
                        .orElse(null),
                Optional.ofNullable(doctor.getDepartment())
                        .map(department -> department.getMedicalServices())
                        .map(services -> services.stream()
                                .map(MedicalService::getServiceName)
                                .toList())
                        .orElse(List.of()),
                Optional.ofNullable(doctor.getAccount())
                        .map(account -> account.getEmail())
                        .orElse(null)
        );
    }
}