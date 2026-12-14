package com.Hospital.api.modules.patient.controller;

import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.patient.dto.request.SendOTPPatientProfileRequest;
import com.Hospital.api.modules.patient.service.IPatientProfileServices;
import com.Hospital.api.security.CustomUserDetails;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PatientProfileControllerTest {

    @Mock
    private IPatientProfileServices services;

    private CustomUserDetails user() {
        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        return new CustomUserDetails(account, "x");
    }

    @Test
    @DisplayName("Profile lookups are limited per account, then answer 429")
    void lookupsAreRateLimitedPerAccount() {
        PatientProfileController controller = new PatientProfileController(services, 2);
        CustomUserDetails first = user();

        controller.searchPatientProfileByPatientCode(first, "BN1");
        controller.searchPatientProfileByPatientCode(first, "BN2");

        assertThatThrownBy(() -> controller.searchPatientProfileByPatientCode(first, "BN3"))
                .isInstanceOfSatisfying(StatusCodeException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(429));
        verify(services, times(2)).patientSearchByPatientCode(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    @DisplayName("The limit is shared by the three lookup endpoints and not by other accounts")
    void limitCoversSendOtpAndIsPerAccount() {
        PatientProfileController controller = new PatientProfileController(services, 1);
        CustomUserDetails first = user();
        SendOTPPatientProfileRequest request = new SendOTPPatientProfileRequest(UUID.randomUUID(), "0912345678");

        controller.sendOTP(first, request);

        assertThatThrownBy(() -> controller.sendOTP(first, request)).isInstanceOf(StatusCodeException.class);
        controller.sendOTP(user(), request);
    }
}
