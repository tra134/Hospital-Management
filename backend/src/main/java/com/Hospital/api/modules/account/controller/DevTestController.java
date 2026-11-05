package com.Hospital.api.modules.account.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.account.service.IAccountServices;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Debug-only endpoint that exposes OTPs in plaintext.
 * Only exists when spring.profiles.active includes "dev" or "test".
 * NEVER deploy to production — this is a security hole by design.
 */
@RestController
@RequestMapping("/api/auth")
@Profile({"dev", "test"})
public class DevTestController {

    private final IAccountServices accountServices;

    public DevTestController(IAccountServices accountServices) {
        this.accountServices = accountServices;
    }

    @GetMapping("/otp-test")
    public ResponseEntity<GeneralResponse> otpTest(
            @RequestParam(name = "phone") String phone
    ) {
        String otp = accountServices.otpTest(phone);
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("OTP retrieved (dev/test only)")
                        .data(otp)
                        .statusCode(HttpStatus.OK.value())
                        .build()
        );
    }
}
