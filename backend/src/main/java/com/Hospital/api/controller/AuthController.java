package com.Hospital.api.controller;

import com.Hospital.api.dto.request.*;
import com.google.firebase.messaging.FirebaseMessagingException;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")

public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final IAccountServices accountServices;
    private final IDeviceServices deviceServices;
    @Value("${security.secret.password}")
    private String secretPassword;


    public AuthController(AuthenticationManager authenticationManager,
                          JwtTokenProvider jwtTokenProvider,
                          IAccountServices accountServices,
                          IDeviceServices deviceServices) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.accountServices = accountServices;
        this.deviceServices = deviceServices;
    }

    @PostMapping("/login-password")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {
        if (!accountServices.loginWithPassword(
                loginRequest.emailOrPhoneNumber(),
                loginRequest.passwordOrOTP()
        ))
            return ResponseEntity.status(401).body(GeneralResponse.builder()
                    .success(false)
                    .message("Login failed")
                    .statusCode(401)
                    .build());

        return authenticate(loginRequest);
    }
}
