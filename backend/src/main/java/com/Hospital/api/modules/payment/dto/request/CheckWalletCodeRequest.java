package com.Hospital.api.modules.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CheckWalletCodeRequest(
        @NotBlank(message = "PIN code is required")
        @Pattern(regexp = "^[0-9]{6}$", message = "PIN code must be a 6-digit number")
        String pinCode
) {}