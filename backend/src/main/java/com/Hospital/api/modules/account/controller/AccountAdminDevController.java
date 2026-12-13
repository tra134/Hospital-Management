package com.Hospital.api.modules.account.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.account.service.IAccountServices;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin OTP test endpoint. It returns OTP details, so it only exists in the "dev" and "test"
 * profiles and is never registered in production.
 */
@RestController
@RequestMapping("/api/admin/accounts")
@PreAuthorize("hasRole('ADMIN')")
@Profile({"dev", "test"})
public class AccountAdminDevController {

    private final IAccountServices accountServices;

    public AccountAdminDevController(IAccountServices accountServices) {
        this.accountServices = accountServices;
    }

    @GetMapping("/otp-test/{phone}")
    public ResponseEntity<?> otpTest(@PathVariable String phone) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("OTP test successfully")
                        .data(accountServices.otpTest(phone))
                        .build()
        );
    }
}
