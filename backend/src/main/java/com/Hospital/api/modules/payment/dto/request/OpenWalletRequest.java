package com.Hospital.api.modules.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OpenWalletRequest(
        @NotBlank(message = "Pin code is required")
        @Pattern(regexp = "^[0-9]{6}$", message = "Pin code must be 6 digits")
        String pinCode,

        @NotBlank(message = "Re-pin code is required")
        @Pattern(regexp = "^[0-9]{6}$", message = "Re-pin code must be 6 digits")
        String rePinCode
) {
    public OpenWalletRequest {
        if (pinCode != null && rePinCode != null && !pinCode.equals(rePinCode)) {
            throw new IllegalArgumentException("PIN code and confirmation PIN code do not match");
        }
    }
}