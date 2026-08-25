package com.Hospital.api.dto.request;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "email or phone number is required")
        String emailOrPhoneNumber,

        @NotBlank(message = "password or OTP is required")
        String passwordOrOTP
) {
}