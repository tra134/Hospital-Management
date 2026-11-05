package com.Hospital.api.modules.account.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CheckAccountExistRequest(
        @NotBlank(message = "Email or phone number is required")
        @Pattern(
                regexp = "^(0\\d{9}|[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,})$",
                message = "Invalid email or phone number"
        )
        String emailOrPhoneNumber
) {}
