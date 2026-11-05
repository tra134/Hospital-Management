package com.Hospital.api.modules.account.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record RemoteLogoutRequest(
        @NotBlank(message = "Logout token ID is required")
        @NotNull
        String logOutTokenId
) {}