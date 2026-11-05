package com.Hospital.api.modules.account.dto.response;

import com.Hospital.api.modules.patient.dto.response.PatientProfileResponse;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.staff.entity.Cashier;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.LaboratoryTechnician;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.staff.entity.Pharmacist;
import com.Hospital.api.modules.staff.entity.Staff;
import com.Hospital.api.modules.staff.entity.SupportAgent;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record AccountResponse(
        UUID userId,
        String fullName,
        String phoneNumber,
        String departmentName,
        String email,
        String role,
        List<PatientProfileResponse> patientProfiles,
        boolean headOfDepartment,
        boolean deleted,
        String avatar
) {
    public static AccountResponse from(Account account) {
        Staff staff = account.getStaff();

        if (staff == null) {
            List<PatientProfileResponse> profiles = account.getPatientProfile() == null
                    ? List.of()
                    : account.getPatientProfile().stream()
                    .map(PatientProfileResponse::summary)
                    .toList();

            return new AccountResponse(
                    account.getUserId(),
                    account.getFullName(),
                    account.getPhoneNumber(),
                    null,
                    account.getEmail(),
                    resolveRoleLabel(null),
                    profiles,
                    false,
                    account.isDeleted(),
                    account.getAvatar()
            );
        }

        return new AccountResponse(
                account.getUserId(),
                account.getFullName(),
                account.getPhoneNumber(),
                resolveDepartmentName(staff),
                account.getEmail(),
                resolveRoleLabel(staff),
                List.of(),
                resolveHeadOfDepartment(staff),
                account.isDeleted(),
                account.getAvatar()
        );
    }

    private static String resolveRoleLabel(Staff staff) {
        if (staff == null) return "Bệnh nhân";
        if (staff instanceof Doctor) return "Bác sĩ";
        if (staff instanceof Nurse) return "Điều dưỡng";
        if (staff instanceof Cashier) return "Thu ngân";
        if (staff instanceof Pharmacist) return "Dược sĩ";
        if (staff instanceof LaboratoryTechnician) return "Bác sĩ xét nghiệm";
        if (staff instanceof SupportAgent) return "Hỗ trợ viên";
        return "Quản lý";
    }

    private static String resolveDepartmentName(Staff staff) {
        Department department = null;
        if (staff instanceof Doctor doctor) {
            department = doctor.getDepartment();
        } else if (staff instanceof Nurse nurse) {
            department = nurse.getDepartment();
        }
        return Optional.ofNullable(department)
                .map(Department::getDepartmentName)
                .orElse(null);
    }

    private static boolean resolveHeadOfDepartment(Staff staff) {
        if (staff instanceof Doctor doctor) return doctor.isHeadOfDepartment();
        if (staff instanceof Nurse nurse) return nurse.isHeadOfDepartment();
        return false;
    }
}