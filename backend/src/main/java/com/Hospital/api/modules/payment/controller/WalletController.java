package com.Hospital.api.modules.payment.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.payment.dto.request.CheckWalletCodeRequest;
import com.Hospital.api.modules.payment.dto.request.OpenWalletRequest;
import com.Hospital.api.modules.payment.dto.request.TopUpWalletRequest;
import com.Hospital.api.modules.payment.service.IWalletServices;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallet")
@PreAuthorize("hasRole('ROLE_USER')")
public class WalletController {
    private final IWalletServices walletServices;

    public WalletController(IWalletServices walletServices) {
        this.walletServices = walletServices;
    }

    @PostMapping("/top-up")
    public ResponseEntity<?> topUpWallet(
            @RequestHeader("Authorization") String authorization,
            @RequestBody @Valid TopUpWalletRequest topUpWalletRequest,
            HttpServletRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Top up wallet successfully",
                walletServices.topUpWallet(authorization, topUpWalletRequest, request.getHeader("origin"))));
    }

    @PostMapping("/open-wallet")
    public ResponseEntity<?> openWallet(
            @RequestHeader("Authorization") String authorization,
            @RequestBody @Valid OpenWalletRequest openWalletRequest
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Open wallet successfully",
                walletServices.openWallet(authorization, openWalletRequest)));
    }

    @PostMapping("/check-wallet-code")
    public ResponseEntity<?> checkWalletCode(
            @RequestHeader("Authorization") String authorization,
            @RequestBody @Valid CheckWalletCodeRequest checkWalletCodeRequest
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Check wallet code successfully",
                walletServices.checkWalletCode(authorization, checkWalletCodeRequest.pinCode())));
    }

    @GetMapping("/wallet-info")
    public ResponseEntity<?> getWalletInfo(
            @RequestHeader("Authorization") String authorization
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get wallet info successfully",
                walletServices.getWalletInfo(authorization)));
    }

    @GetMapping("/statistic")
    public ResponseEntity<?> getWalletStatistic(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(name = "month") int month,
            @RequestParam(name = "year") int year
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get wallet statistic successfully",
                walletServices.getWalletStatistic(authorization, month, year)));
    }
}
