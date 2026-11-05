package com.Hospital.api.modules.account.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ForgetPasswordDataRequest(
        @NotBlank(message = "OTP is required")
        String otp,

        @NotBlank(message = "Phone number is required")
        String phoneNumber,

        @NotBlank(message = "New password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        String newPassword,

        @NotBlank(message = "Please confirm your new password")
        String confirmNewPassword
) {
}