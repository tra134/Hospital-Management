package com.Hospital.api.modules.account.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.account.dto.request.LoginRequest;
import com.Hospital.api.modules.account.dto.response.CheckTokenResponse;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.account.service.IDeviceServices;
import com.Hospital.api.security.CustomUserDetails;
import com.Hospital.api.security.CustomUserDetailsService;
import com.Hospital.api.security.JwtTokenProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtTokenProvider jwtTokenProvider;
    @Mock
    private IAccountServices accountServices;
    @Mock
    private IDeviceServices deviceServices;
    @Mock
    private CustomUserDetailsService userDetailsService;

    private AuthController controller() {
        return new AuthController(authenticationManager, jwtTokenProvider, deviceServices,
                accountServices, userDetailsService);
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private Account account() {
        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        return account;
    }

    @Test
    @DisplayName("Login reads the account once: the account that passed the check becomes the user details")
    void login_usesTheCheckedAccount() {
        Account account = account();
        CustomUserDetails details = new CustomUserDetails(account, "x");
        when(accountServices.authenticateWithPassword("0912345678", "pw")).thenReturn(account);
        when(userDetailsService.toUserDetails(account)).thenReturn(details);
        when(jwtTokenProvider.generateToken(details)).thenReturn(Map.of("token", "jwt", "tokenId", "tid"));
        when(deviceServices.saveDeviceJwtToken("tid", account)).thenReturn(true);

        ResponseEntity<GeneralResponse> response = controller().login(new LoginRequest("0912345678", "pw"));

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().data()).isEqualTo("jwt");
        verify(userDetailsService, never()).loadUserByUsername(any());
        verify(accountServices, never()).findAccount(any());
    }

    @Test
    @DisplayName("A failed login answers 401 and creates no token")
    void login_failed() {
        when(accountServices.authenticateWithPassword("0912345678", "bad")).thenReturn(null);

        ResponseEntity<GeneralResponse> response = controller().login(new LoginRequest("0912345678", "bad"));

        assertThat(response.getStatusCode().value()).isEqualTo(401);
        verifyNoMoreInteractions(deviceServices, jwtTokenProvider, userDetailsService);
    }

    @Test
    @DisplayName("check-token answers from the principal and never looks the token up again")
    void checkToken_usesPrincipal() {
        Account account = account();
        CheckTokenResponse body = CheckTokenResponse.builder().valid(true).fullName("An").build();
        when(accountServices.checkToken(account)).thenReturn(body);

        ResponseEntity<GeneralResponse> response = controller().checkToken(new CustomUserDetails(account, "x"));

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().success()).isTrue();
        verify(accountServices, never()).findAccountByToken(any());
    }

    @Test
    @DisplayName("check-token without a principal answers 401")
    void checkToken_noPrincipal() {
        when(accountServices.checkToken(null)).thenReturn(CheckTokenResponse.builder().valid(false).build());

        assertThat(controller().checkToken(null).getStatusCode().value()).isEqualTo(401);
    }

    @Test
    @DisplayName("check-info answers from the principal")
    void checkInfo_usesPrincipal() {
        Account account = account();
        when(accountServices.checkInfo(account)).thenReturn(Map.of("fullName", "An"));

        ResponseEntity<GeneralResponse> response = controller().checkInfo(new CustomUserDetails(account, "x"));

        assertThat(response.getBody().data()).isEqualTo(Map.of("fullName", "An"));
        verify(accountServices, never()).findAccountByToken(any());
    }
}
