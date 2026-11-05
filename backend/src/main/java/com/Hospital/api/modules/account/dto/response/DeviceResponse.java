package com.Hospital.api.modules.account.dto.response;

import com.Hospital.api.modules.account.entity.Device;

import java.time.Instant;

public record DeviceResponse(
        String deviceId,
        String deviceName,
        String systemName,
        String systemVersion,
        String jwtTokenId,
        Instant lastAccessedAt,
        Instant firstAccessedAt,
        boolean isThisDevice
) {
    public static DeviceResponse from(Device device, boolean isThisDevice){
        return new DeviceResponse(
                device.getDeviceId(),
                device.getDeviceName(),
                device.getSystemName(),
                device.getSystemVersion(),
                device.getJwtTokenId(),
                device.getLastAccessedAt(),
                device.getFirstAccessedAt(),
                isThisDevice
        );
    }
}