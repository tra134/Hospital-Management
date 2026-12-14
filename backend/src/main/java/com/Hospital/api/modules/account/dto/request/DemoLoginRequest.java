package com.Hospital.api.modules.account.dto.request;

import com.Hospital.api.modules.account.constant.DemoRole;
import jakarta.validation.constraints.NotNull;

public record DemoLoginRequest(
        @NotNull(message = "role is required")
        DemoRole role
) {
}
