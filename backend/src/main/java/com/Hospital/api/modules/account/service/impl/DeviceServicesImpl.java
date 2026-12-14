package com.Hospital.api.modules.account.service.impl;

import com.Hospital.api.modules.account.dto.request.UpdateDeviceInfoRequest;
import com.Hospital.api.modules.account.dto.response.DeviceResponse;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.entity.Device;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.modules.account.repository.DeviceRepository;
import com.Hospital.api.security.JwtTokenProvider;
import com.Hospital.api.modules.account.service.IDeviceServices;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class DeviceServicesImpl implements IDeviceServices {

    private final DeviceRepository deviceRepository;
    private final JwtTokenProvider tokenProvider;
    private final DeviceAuthorizationCache authorizationCache;

    public DeviceServicesImpl(DeviceRepository deviceRepository,
                              JwtTokenProvider tokenProvider,
                              DeviceAuthorizationCache authorizationCache) {
        this.deviceRepository = deviceRepository;
        this.tokenProvider = tokenProvider;
        this.authorizationCache = authorizationCache;
    }

    @Override
    public boolean updateDeviceInfo(UpdateDeviceInfoRequest request,
                                    Account account,
                                    String jwtTokenId) {
        Optional<Device> optionalDevice = deviceRepository.findByDeviceIdAndJwtTokenId(request.deviceId(), jwtTokenId);

        Device device;
        if (optionalDevice.isEmpty()) {
            Optional<Device> optionalDeviceByJwtTokenId = deviceRepository.findByJwtTokenId(jwtTokenId);
            if (optionalDeviceByJwtTokenId.isEmpty()) {
                return false;
            }
            device = optionalDeviceByJwtTokenId.get();
            device.setDeviceId(request.deviceId());
        } else {
            device = optionalDevice.get();
        }

        device.setAccount(account);
        device.setDeviceName(request.deviceName());
        device.setSystemName(request.systemName());
        device.setSystemVersion(request.systemVersion());
        device.setFcmToken(request.fcmToken());
        device.setLastAccessedAt(Instant.now());

        deviceRepository.save(device);
        return true;
    }

    @Override
    public boolean saveDeviceJwtToken(String jwtTokenId,
                                      Account account) {
        Device device = new Device();
        device.setJwtTokenId(jwtTokenId);
        device.setAccount(account);
        device.setFirstAccessedAt(Instant.now());
        device.setLastAccessedAt(Instant.now());

        deviceRepository.save(device);
        return true;
    }

    @Override
    public boolean checkAuthorizationDevice(String tokenId) {
        if (authorizationCache.isAuthorized(tokenId)) {
            return true;
        }
        Optional<Device> optionalDevice = deviceRepository.findByJwtTokenId(tokenId);
        boolean authorized = optionalDevice.isPresent() && !optionalDevice.get().isDeleted();
        if (authorized) {
            authorizationCache.markAuthorized(tokenId);
        }
        return authorized;
    }

    @Override
    public boolean deleteDeviceJwtToken(String tokenId) {
        Optional<Device> optionalDevice = deviceRepository.findByJwtTokenId(tokenId);
        if (optionalDevice.isEmpty()) {
            authorizationCache.evict(tokenId);
            return false;
        }

        deviceRepository.delete(optionalDevice.get());
        authorizationCache.evict(tokenId);
        return true;
    }

    @Override
    public List<DeviceResponse> getDevicesByAccount(Account account,
                                                    String jwtTokenId) {
        List<Device> devices = deviceRepository.findDevicesByAccountAndDeletedIsFalse(account);

        return devices.stream()
                .map(device -> DeviceResponse.from(device, device.getJwtTokenId().equals(jwtTokenId)))
                .sorted(Comparator.comparing(DeviceResponse::isThisDevice).reversed())
                .toList();
    }

    @Override
    public boolean remoteLogout(Account account,
                                String logoutTokenId) {
        Optional<Device> optionalDevice = deviceRepository.findByAccountAndJwtTokenId(account, logoutTokenId);
        if (optionalDevice.isEmpty()) {
            throw new BadRequestException("Logout token id not valid", 10005);
        }

        deviceRepository.delete(optionalDevice.get());
        authorizationCache.evict(logoutTokenId);
        return true;
    }

    @Override
    public boolean remoteLogoutAll(Account account,
                                   String jwtTokenId) {
        List<Device> devices = deviceRepository.findOtherDevices(account, jwtTokenId);
        devices.forEach(device -> {
            deviceRepository.delete(device);
            authorizationCache.evict(device.getJwtTokenId());
        });
        return true;
    }
}