package com.Hospital.api.modules.account.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank(message = "Old password is required")
        String oldPassword,

        @NotBlank(message = "New password is required")
        @Size(min = 6, max = 32, message = "New password must be between 6 and 32 characters")
        String newPassword,

        @NotBlank(message = "Confirmation password is required")
        String confirmNewPassword
) {
    public ChangePasswordRequest{
        if(newPassword != null && confirmNewPassword != null && !newPassword.equals(confirmNewPassword)){
            throw new IllegalArgumentException("New password and confirm password are not equal");
        }
    }
}
