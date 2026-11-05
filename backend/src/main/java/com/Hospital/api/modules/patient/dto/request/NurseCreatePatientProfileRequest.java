package com.Hospital.api.modules.patient.dto.request;

import com.Hospital.api.common.constant.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record NurseCreatePatientProfileRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name must not exceed 100 characters")
        String fullName,

        @NotNull(message = "Date of birth is required")
        @Past(message = "Date of birth must be in the past")
        LocalDate dateOfBirth,

        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = "^\\d{10}$", message = "Phone number must be 10 digits")
        String phoneNumber,

        @Pattern(regexp = "^\\d{9}$|^\\d{12}$", message = "Identity number must be 9 or 12 digits")
        String identityNumber, // optional: null = not provided

        @NotNull(message = "Nation is required")
        @Positive(message = "Nation id must be greater than 0")
        Integer nationId,

        @NotNull(message = "Gender is required")
        Gender gender,

        @NotBlank(message = "Street name is required")
        @Size(max = 200, message = "Street name must not exceed 200 characters")
        String streetName,

        @NotNull(message = "Ward is required")
        @Positive(message = "Ward id must be greater than 0")
        Integer wardId
) {
    public NurseCreatePatientProfileRequest {
        fullName = fullName == null ? null : fullName.trim();
        phoneNumber = phoneNumber == null ? null : phoneNumber.trim();
        identityNumber = (identityNumber == null || identityNumber.isBlank())
                ? null
                : identityNumber.trim();
        streetName = streetName == null ? null : streetName.trim();
    }
}