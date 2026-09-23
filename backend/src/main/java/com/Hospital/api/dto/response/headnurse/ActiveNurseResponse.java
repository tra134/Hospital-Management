package com.Hospital.api.dto.response.headnurse;

import com.Hospital.api.constant.NurseType;
import com.Hospital.api.entity.Nurse;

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