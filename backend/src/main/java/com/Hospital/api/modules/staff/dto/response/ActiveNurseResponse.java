package com.Hospital.api.modules.staff.dto.response;

import com.Hospital.api.modules.staff.constant.NurseType;
import com.Hospital.api.modules.staff.entity.Nurse;

import java.util.Optional;
import java.util.UUID;

public record ActiveNurseResponse(
        UUID staffId,
        String fullName,
        String phoneNumber,
        String departmentName,
        NurseType nurseType,
        String email,
        String avatar
) {
    public static ActiveNurseResponse from(Nurse nurse) {
        return new ActiveNurseResponse(
                nurse.getStaffId(),
                nurse.getFullName(),
                nurse.getPhoneNumber(),
                Optional.ofNullable(nurse.getDepartment())
                        .map(department -> department.getDepartmentName())
                        .orElse(null),
                nurse.getNurseType(),
                Optional.ofNullable(nurse.getAccount())
                        .map(account -> account.getEmail())
                        .orElse(null),
                nurse.getAvatar()
        );
    }
}