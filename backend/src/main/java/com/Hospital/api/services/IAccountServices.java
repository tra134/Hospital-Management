package com.Hospital.api.services;

import com.google.firebase.messaging.FirebaseMessagingException;
import com.Hospital.api.constant.Role;
import com.Hospital.api.dto.request.ChangePasswordRequest;
import com.Hospital.api.dto.request.ForgetPasswordDataRequest;
import com.Hospital.api.dto.request.RegisterRequest;
import com.Hospital.api.dto.request.UpdateDeviceInfoRequest;
import com.Hospital.api.dto.response.CheckTokenResponse;
import com.Hospital.api.dto.response.DeviceResponse;
import com.Hospital.api.dto.response.admin.AccountResponse;
import com.Hospital.api.dto.response.admin.FilteredAccountsResponse;
import com.Hospital.api.entity.Account;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface IAccountServices {
    Account findAccount(String emailOrPhone);

    boolean loginWithPassword(String emailOrPhone,
                              String password);

    boolean loginWithOtp(String emailOrPhone,
                         String otp);

    boolean checkAccountExistAndSendOtp(String emailOrPhone) throws FirebaseMessagingException;

    Account register(RegisterRequest request);

    boolean sendOTP(String emailOrPhone) throws FirebaseMessagingException;

    CheckTokenResponse checkToken(String token);

    Account findAccountByToken(String token);

    FilteredAccountsResponse getPaginationFilteredAccounts(
            String search,
            int page,
            int limit,
            List<Role> accountRole,
            List<Boolean> accountStatus
    );

    AccountResponse getAccountById(UUID userId);

    boolean deleteAccount(UUID userID);

    AccountResponse restoreAccount(UUID userId);

    Map<String, String> checkInfo(String token);

    String otpTest(String phone);

    boolean sendOTPForgetPassword(String phoneNumber) throws FirebaseMessagingException;

    boolean verifyForgetPassword(ForgetPasswordDataRequest request);

    boolean changePassword(String token,
                           ChangePasswordRequest request);

    boolean updateDeviceInfo(String token,
                             UpdateDeviceInfoRequest request);

    boolean logout(String token);

    List<DeviceResponse> getDevices(String token);

    boolean remoteLogout(String logoutTokenId,
                         String token);

    boolean remoteLogoutAll(String token);

    void saveAccount(Account account);

    CheckTokenResponse updateProfile(String token,
                                     MultipartFile avatar,
                                     String fullName);
}