package com.Hospital.api.modules.account.service;

import com.google.firebase.messaging.FirebaseMessagingException;
import com.Hospital.api.modules.account.constant.Role;
import com.Hospital.api.modules.account.dto.request.ChangePasswordRequest;
import com.Hospital.api.modules.account.dto.request.ForgetPasswordDataRequest;
import com.Hospital.api.modules.account.dto.request.RegisterRequest;
import com.Hospital.api.modules.account.dto.request.UpdateDeviceInfoRequest;
import com.Hospital.api.modules.account.dto.response.CheckTokenResponse;
import com.Hospital.api.modules.account.dto.response.DeviceResponse;
import com.Hospital.api.modules.account.dto.response.AccountResponse;
import com.Hospital.api.modules.account.dto.response.FilteredAccountsResponse;
import com.Hospital.api.modules.account.entity.Account;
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

    /** Same check as {@link #loginWithPassword}, but returns the account so login reads it once; null when it fails. */
    Account authenticateWithPassword(String emailOrPhone, String password);

    /** Same check as {@link #loginWithOtp}, but returns the account so login reads it once; null when it fails. */
    Account authenticateWithOtp(String emailOrPhone, String otp);

    boolean checkAccountExistAndSendOtp(String emailOrPhone) throws FirebaseMessagingException;

    Account register(RegisterRequest request);

    boolean sendOTP(String emailOrPhone) throws FirebaseMessagingException;

    /** Builds the response from the account the JWT filter already loaded; null means no valid account. */
    CheckTokenResponse checkToken(Account account);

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

    /** Reads the account the JWT filter already loaded; null in, null out. */
    Map<String, String> checkInfo(Account account);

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