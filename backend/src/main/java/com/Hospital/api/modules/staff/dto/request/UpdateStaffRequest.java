package com.Hospital.api.modules.staff.dto.request;

import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.staff.constant.NurseType;
import com.Hospital.api.modules.account.constant.Role;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

public record UpdateStaffRequest(
        @NotNull(message = "Role is required")
        Role role,

        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name must not exceed 100 characters")
        String fullName,

        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = "^\\d{10}$", message = "Phone number must be 10 digits")
        String phoneNumber,

        @NotBlank(message = "Identity number is required")
        @Pattern(regexp = "^\\d{9}$|^\\d{12}$", message = "Identity number must be 9 or 12 digits")
        String identityNumber,

        @NotNull(message = "Date of birth is required")
        @Past(message = "Date of birth must be in the past")
        LocalDate dateOfBirth,

        @NotNull(message = "Gender is required")
        Gender gender,

        MultipartFile avatar, // optional: null or empty = keep existing avatar

        Degree degree,
        Integer departmentId,
        NurseType nurseType
) {
    public UpdateStaffRequest {
        fullName = fullName == null ? null : fullName.trim();
        phoneNumber = phoneNumber == null ? null : phoneNumber.trim();
        identityNumber = identityNumber == null ? null : identityNumber.trim();
    }

    @AssertTrue(message = "Degree and department are required for doctors; nurse type is required for nurses")
    public boolean isRoleSpecificDataValid() {
        if (role == null) return true;
        return switch (role) {
            case DOCTOR -> degree != null && departmentId != null;
            case NURSE -> nurseType != null;
            default -> true;
        };
    }
}