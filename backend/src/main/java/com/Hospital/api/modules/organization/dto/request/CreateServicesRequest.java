package com.Hospital.api.modules.organization.dto.request;

import com.Hospital.api.modules.organization.constant.ServiceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record CreateServicesRequest(
        @NotBlank(message = "Service name is required")
        String serviceName,

        @PositiveOrZero(message = "Price cannot be negative")
        double price,

        @NotNull(message = "Service type must not be null")
        ServiceType serviceType,

        @NotNull(message = "Department is required")
        Integer departmentId
) {
}