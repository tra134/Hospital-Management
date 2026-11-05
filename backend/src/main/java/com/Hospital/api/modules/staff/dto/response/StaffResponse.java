package com.Hospital.api.modules.staff.dto.response;

import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.modules.staff.constant.NurseType;
import com.Hospital.api.modules.staff.entity.Cashier;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.LaboratoryTechnician;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.staff.entity.Pharmacist;
import com.Hospital.api.modules.staff.entity.Staff;
import com.Hospital.api.modules.staff.entity.SupportAgent;

import java.time.LocalDate;
import java.util.UUID;

public record StaffResponse(
        UUID staffId,
        String fullName,
        String phoneNumber,
        String identityNumber,
        String role,
        int gender,
        String email,
        Department department,
        String departmentName,
        LocalDate dateOfBirth,
        boolean headOfDepartment,
        Degree degree,
        String avatar,
        NurseType nurseType,
        boolean deleted,
        double rating,
        int numberOfRating
) {
    public static StaffResponse from(Staff staff) {
        String email = staff.getAccount() == null ? "Chưa cập nhật" : staff.getAccount().getEmail();
        int gender = staff.getGender() == null ? 0 : staff.getGender().ordinal();

        if (staff instanceof Doctor doctor) {
            Department department = doctor.getDepartment();
            return new StaffResponse(
                    staff.getStaffId(), staff.getFullName(), staff.getPhoneNumber(), staff.getIdentityNumber(),
                    "Bác sĩ", gender, email, department,
                    department == null ? null : department.getDepartmentName(),
                    staff.getDateOfBirth(), doctor.isHeadOfDepartment(), doctor.getDegree(), staff.getAvatar(),
                    null, staff.isDeleted(), doctor.getRating(), doctor.getRatings().size()
            );
        }
        if (staff instanceof Nurse nurse) {
            Department department = nurse.getDepartment();
            return new StaffResponse(
                    staff.getStaffId(), staff.getFullName(), staff.getPhoneNumber(), staff.getIdentityNumber(),
                    "Điều dưỡng", gender, email, department,
                    department == null ? null : department.getDepartmentName(),
                    staff.getDateOfBirth(), nurse.isHeadOfDepartment(), null, staff.getAvatar(),
                    nurse.getNurseType(), staff.isDeleted(), 0, 0
            );
        }
        return new StaffResponse(
                staff.getStaffId(), staff.getFullName(), staff.getPhoneNumber(), staff.getIdentityNumber(),
                roleName(staff), gender, email, null, null,
                staff.getDateOfBirth(), false, null, staff.getAvatar(),
                null, staff.isDeleted(), 0, 0
        );
    }

    private static String roleName(Staff staff) {
        if (staff instanceof Cashier) return "Thu ngân";
        if (staff instanceof Pharmacist) return "Dược sĩ";
        if (staff instanceof LaboratoryTechnician) return "Bác sĩ xét nghiệm";
        if (staff instanceof SupportAgent) return "Hỗ trợ viên";
        return "Quản lý";
    }
}
