package com.Hospital.api.modules.organization.dto.response;

import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.Nurse;

import java.util.Optional;
import java.util.UUID;

public record DepartmentResponse(
        int departmentId,
        String departmentName,
        String description,
        UUID headDoctorId,
        String headDoctorName,
        UUID headNurseId,
        String headNurseName,
        int totalDoctors,
        boolean deleted
) {
    public static DepartmentResponse from(Department department,
                                          Doctor headDoctor,
                                          Nurse headNurse,
                                          long totalDoctors) {
        return new DepartmentResponse(
                department.getDepartmentId(),
                department.getDepartmentName(),
                department.getDescription(),
                Optional.ofNullable(headDoctor).map(d -> d.getStaffId()).orElse(null),
                Optional.ofNullable(headDoctor).map(d -> d.getFullName()).orElse(null),
                Optional.ofNullable(headNurse).map(n -> n.getStaffId()).orElse(null),
                Optional.ofNullable(headNurse).map(n -> n.getFullName()).orElse(null),
                (int) totalDoctors,
                department.isDeleted()
        );
    }
}