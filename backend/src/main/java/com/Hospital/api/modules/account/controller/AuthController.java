package com.Hospital.api.modules.account.controller;

import com.Hospital.api.modules.account.dto.request.ChangePasswordRequest;
import com.Hospital.api.modules.account.dto.request.CheckAccountExistRequest;
import com.Hospital.api.modules.account.dto.request.ForgetPasswordDataRequest;
import com.Hospital.api.modules.account.dto.request.ForgetPasswordRequest;
import com.Hospital.api.modules.account.dto.request.LoginRequest;
import com.Hospital.api.modules.account.dto.request.RegisterRequest;
import com.Hospital.api.modules.account.dto.request.RemoteLogoutRequest;
import com.Hospital.api.modules.account.dto.request.UpdateDeviceInfoRequest;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.Hospital.api.modules.account.dto.response.CheckTokenResponse;
import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.security.CustomUserDetails;
import com.Hospital.api.security.CustomUserDetailsService;
import com.Hospital.api.security.JwtTokenProvider;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.account.service.IDeviceServices;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final IAccountServices accountServices;
    private final IDeviceServices deviceServices;
    private final CustomUserDetailsService userDetailsService;
    @Value("${security.secret.password}")
    private String secretPassword;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtTokenProvider jwtTokenProvider,
            IDeviceServices deviceServices,
            IAccountServices accountServices,
            CustomUserDetailsService userDetailsService
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.accountServices = accountServices;
        this.deviceServices = deviceServices;
        this.userDetailsService = userDetailsService;
    }

    @PostMapping("/login-password")
    public ResponseEntity<GeneralResponse> login(
            @RequestBody @Valid LoginRequest loginRequest
    ) {
        boolean valid = accountServices.loginWithPassword(
                loginRequest.emailOrPhoneNumber(),
                loginRequest.passwordOrOTP()
        );

        if (!valid) {
            return error(HttpStatus.UNAUTHORIZED, "Login failed", null);
        }

        return authenticate(loginRequest);
    }

    @PostMapping("/login-otp")
    public ResponseEntity<GeneralResponse> loginWithOtp(
            @RequestBody @Valid LoginRequest loginRequest
    ) {
        boolean valid = accountServices.loginWithOtp(
                loginRequest.emailOrPhoneNumber(),
                loginRequest.passwordOrOTP()
        );

        if (!valid) {
            return error(HttpStatus.UNAUTHORIZED, "Login failed", null);
        }

        return authenticate(loginRequest);
    }

    private ResponseEntity<GeneralResponse> authenticate(LoginRequest loginRequest) {

        CustomUserDetails userDetails =
                (CustomUserDetails) userDetailsService.loadUserByUsername(
                        loginRequest.emailOrPhoneNumber()
                );

        UsernamePasswordAuthenticationToken authenticationToken =
                new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities()
                );
        authenticationToken.setDetails(userDetails);
        SecurityContextHolder.getContext().setAuthentication(authenticationToken);

        Map<String, String> result =
                jwtTokenProvider.generateToken(userDetails);

        boolean deviceSaved = deviceServices.saveDeviceJwtToken(
                result.get("tokenId"),
                userDetails.getAccount()
        );

        if (!deviceSaved) {
            log.warn(
                    "Failed to save device JWT token for account {}",
                    userDetails.getAccount().getUserId()
            );
        }

        return success("Login success", result.get("token"));
    }

    @PostMapping("/check-account-exist")
    public ResponseEntity<GeneralResponse> checkAccountExistAndSendOtp(
            @RequestBody @Valid CheckAccountExistRequest request
    ) throws FirebaseMessagingException {

        boolean accountMissing =
                accountServices.checkAccountExistAndSendOtp(
                        request.emailOrPhoneNumber()
                );

        if (accountMissing) {

            HttpStatus status =
                    request.emailOrPhoneNumber().contains("@")
                            ? HttpStatus.BAD_REQUEST
                            : HttpStatus.OK;

            return error(status, "Account not exist", false);
        }

        return success("Account exist", true);
    }

    @PostMapping("/register")
    public ResponseEntity<GeneralResponse> register(
            @RequestBody @Valid RegisterRequest request
    ) {

        Account account = accountServices.register(request);

        // Record must be created with its values.
        // No setter / no empty constructor.
        LoginRequest loginRequest = new LoginRequest(
                request.phoneNumber(),
                request.password()
        );

        return authenticate(loginRequest);
    }

    @PostMapping("/send-otp")
    public ResponseEntity<GeneralResponse> sendOtp(
            @RequestBody CheckAccountExistRequest request
    ) throws FirebaseMessagingException {

        boolean sent =
                accountServices.sendOTP(
                        request.emailOrPhoneNumber()
                );

        if (sent) {
            return success("Send OTP success", true);
        }

        return error(
                HttpStatus.NOT_FOUND,
                "Send OTP failed",
                false
        );
    }

    @GetMapping("/check-token")
    public ResponseEntity<GeneralResponse> checkToken(
            @RequestHeader(name = "Authorization") String token
    ) {

        CheckTokenResponse response =
                accountServices.checkToken(token);

        HttpStatus status =
                response.valid()
                        ? HttpStatus.OK
                        : HttpStatus.UNAUTHORIZED;

        return ResponseEntity.status(status)
                .body(
                        GeneralResponse.builder()
                                .success(response.valid())
                                .message(
                                        response.valid()
                                                ? "Token is valid"
                                                : "Token is invalid"
                                )
                                .statusCode(status.value())
                                .data(response)
                                .build()
                );
    }

    @GetMapping("/check-info")
    public ResponseEntity<GeneralResponse> checkInfo(
            @RequestHeader(name = "Authorization") String token
    ) {

        Map<String, String> data =
                accountServices.checkInfo(token);

        return success("Get info success", data);
    }

    @PostMapping("/forget-password")
    public ResponseEntity<GeneralResponse> sendOTPForgetPassword(
            @RequestBody ForgetPasswordRequest request
    ) throws FirebaseMessagingException {

        return success(
                "Send OTP success",
                accountServices.sendOTPForgetPassword(
                        request.phoneNumber()
                )
        );
    }

    @PostMapping("/forget-password/verify-change-password")
    public ResponseEntity<GeneralResponse> verifyForgetPassword(
            @RequestBody ForgetPasswordDataRequest request
    ) {

        return success(
                "Reset password success",
                accountServices.verifyForgetPassword(request)
        );
    }

    @PostMapping("/change-password")
    public ResponseEntity<GeneralResponse> changePassword(
            @RequestHeader(name = "Authorization") String token,
            @RequestBody ChangePasswordRequest request
    ) {

        return success(
                "Change password success",
                accountServices.changePassword(token, request)
        );
    }

    @PostMapping("/update-device-info")
    public ResponseEntity<GeneralResponse> updateDeviceInfo(
            @RequestHeader(name = "Authorization") String token,
            @RequestBody UpdateDeviceInfoRequest request
    ) {

        return success(
                "Update device info success",
                accountServices.updateDeviceInfo(token, request)
        );
    }

    @GetMapping("/logout")
    public ResponseEntity<GeneralResponse> logout(
            @RequestHeader(name = "Authorization") String token
    ) {

        return success(
                "Logout success",
                accountServices.logout(token)
        );
    }

    @GetMapping("/devices")
    public ResponseEntity<GeneralResponse> getDevices(
            @RequestHeader(name = "Authorization") String token
    ) {

        return success(
                "Get devices success",
                accountServices.getDevices(token)
        );
    }

    @PostMapping("/remote-logout")
    public ResponseEntity<GeneralResponse> remoteLogout(
            @RequestHeader(name = "Authorization") String token,
            @RequestBody RemoteLogoutRequest request
    ) {

        return success(
                "Remote logout success",
                accountServices.remoteLogout(
                        request.logOutTokenId(),
                        token
                )
        );
    }

    @GetMapping("/remote-logout-all")
    public ResponseEntity<GeneralResponse> remoteLogoutAll(
            @RequestHeader(name = "Authorization") String token
    ) {

        return success(
                "Remote logout all success",
                accountServices.remoteLogoutAll(token)
        );
    }

    @PostMapping("/update-profile")
    public ResponseEntity<GeneralResponse> updateProfile(
            @RequestHeader(name = "Authorization") String token,
            @RequestParam(name = "avatar", required = false)
            MultipartFile avatar,
            @RequestParam(name = "fullName")
            String name
    ) {

        return success(
                "Update profile success",
                accountServices.updateProfile(
                        token,
                        avatar,
                        name
                )
        );
    }

    private ResponseEntity<GeneralResponse> success(
            String message,
            Object data
    ) {

        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message(message)
                        .data(data)
                        .statusCode(HttpStatus.OK.value())
                        .build()
        );
    }

    private ResponseEntity<GeneralResponse> error(
            HttpStatus status,
            String message,
            Object data
    ) {

        return ResponseEntity.status(status)
                .body(
                        GeneralResponse.builder()
                                .success(false)
                                .message(message)
                                .data(data)
                                .statusCode(status.value())
                                .build()
                );
    }
}