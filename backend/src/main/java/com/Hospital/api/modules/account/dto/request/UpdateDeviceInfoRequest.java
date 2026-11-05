package com.Hospital.api.modules.account.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateDeviceInfoRequest(
        @NotBlank(message = "Device ID is required")
        @Size(max = 100, message = "Device ID must not exceed 100 characters")
        String deviceId,

        @NotBlank(message = "Device name is required")
        @Size(max = 100, message = "Device name must not exceed 100 characters")
        String deviceName,

        @NotBlank(message = "System name is required")
        @Size(max = 50, message = "System name must not exceed 50 characters")
        String systemName,

        @NotBlank(message = "System version is required")
        @Size(max = 50, message = "System version must not exceed 50 characters")
        String systemVersion,

        @NotBlank(message = "FCM token is required")
        @Size(max = 500, message = "FCM token must not exceed 500 characters")
        String fcmToken
) {}