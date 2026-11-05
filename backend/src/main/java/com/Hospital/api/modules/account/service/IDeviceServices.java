package com.Hospital.api.modules.account.service;

import com.Hospital.api.modules.account.dto.request.UpdateDeviceInfoRequest;
import com.Hospital.api.modules.account.dto.response.DeviceResponse;
import com.Hospital.api.modules.account.entity.Account;

import java.util.List;

public interface IDeviceServices {

    boolean updateDeviceInfo(UpdateDeviceInfoRequest request, Account account, String jwtTokenId);

    boolean saveDeviceJwtToken(String jwtTokenId, Account account);

    /**
     * Checks whether the given token ID still corresponds to an active,
     * non-revoked device session (i.e. has not been remote-logged-out).
     */
    boolean checkAuthorizationDevice(String tokenId);

    boolean deleteDeviceJwtToken(String tokenId);

    List<DeviceResponse> getDevicesByAccount(Account account, String jwtTokenId);

    boolean remoteLogout(Account account, String logoutTokenId);

    boolean remoteLogoutAll(Account account, String jwtTokenId);
}