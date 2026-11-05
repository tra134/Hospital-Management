package com.Hospital.api.modules.account.constant;

import com.Hospital.api.modules.account.constant.Role;
import com.Hospital.api.modules.staff.entity.Admin;
import com.Hospital.api.modules.staff.entity.Cashier;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.LaboratoryTechnician;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.staff.entity.Pharmacist;
import com.Hospital.api.modules.staff.entity.Staff;
import com.Hospital.api.modules.staff.entity.SupportAgent;
import java.util.List;
import java.util.Optional;

public class RoleCommon {

    private static final List<Role> STAFF_ROLES = List.of(
            Role.DOCTOR,
            Role.NURSE,
            Role.CASHIER,
            Role.PHARMACIST,
            Role.LABORATORY_TECHNICIAN,
            Role.SUPPORT_AGENT
    );

    public static Optional<Class<? extends Staff>> getClassByRole(Role role) {
        return switch (role) {
            case DOCTOR -> Optional.of(Doctor.class);
            case NURSE -> Optional.of(Nurse.class);
            case CASHIER -> Optional.of(Cashier.class);
            case PHARMACIST -> Optional.of(Pharmacist.class);
            case LABORATORY_TECHNICIAN -> Optional.of(LaboratoryTechnician.class);
            case SUPPORT_AGENT -> Optional.of(SupportAgent.class);
            case ADMIN -> Optional.of(Admin.class);
            default -> Optional.empty(); // PATIENT and any future roles with no Staff mapping
        };
    }

    public static List<Class<? extends Staff>> getClassesByRoles(List<Role> roles) {
        if (roles == null || roles.isEmpty()) {
            return staffRoleClasses();
        }
        return roles.stream()
                .map(RoleCommon::getClassByRole)
                .flatMap(Optional::stream)
                .toList();
    }

    public static List<String> getStringClassesByRoles(List<Role> roles) {
        if (roles == null || roles.isEmpty()) {
            return staffRoleClasses().stream()
                    .map(Class::getSimpleName)
                    .toList();
        }
        return roles.stream()
                .map(RoleCommon::getClassByRole)
                .flatMap(Optional::stream)
                .map(Class::getSimpleName)
                .toList();
    }

    private static List<Class<? extends Staff>> staffRoleClasses() {
        return STAFF_ROLES.stream()
                .map(RoleCommon::getClassByRole)
                .flatMap(Optional::stream)
                .toList();
    }
}