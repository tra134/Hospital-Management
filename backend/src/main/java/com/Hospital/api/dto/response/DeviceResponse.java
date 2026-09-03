package com.Hospital.api.dto.response;

import com.Hospital.api.entity.Device;

import java.util.Date;

public record DeviceResponse(
        String deviceId,
        String deviceName,
        String systemName,
        String systemVersion,
        String jwtTokenId,
        Date lastAccessedAt,
        Date firstAccessedAt,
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