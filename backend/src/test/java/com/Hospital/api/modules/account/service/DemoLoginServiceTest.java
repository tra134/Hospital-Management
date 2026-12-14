package com.Hospital.api.modules.account.service;

import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.modules.account.constant.DemoRole;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.impl.DemoLoginServicesImpl;
import com.Hospital.api.security.CustomUserDetails;
import com.Hospital.api.security.CustomUserDetailsService;
import com.Hospital.api.security.JwtTokenProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemoLoginServiceTest {

    @Mock
    private CustomUserDetailsService userDetailsService;
    @Mock
    private JwtTokenProvider jwtTokenProvider;
    @Mock
    private IDeviceServices deviceServices;

    @InjectMocks
    private DemoLoginServicesImpl service;

    private CustomUserDetails demoUser() {
        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setEmail(DemoRole.Doctor.email());
        return new CustomUserDetails(account, "hash");
    }

    @Test
    @DisplayName("Logs in as the demo account of the role and saves the device token")
    void demoLogin_returnsToken() {
        CustomUserDetails user = demoUser();
        when(userDetailsService.loadUserByUsername("demo.doctor@demo.local")).thenReturn(user);
        when(jwtTokenProvider.generateToken(user)).thenReturn(Map.of("token", "jwt", "tokenId", "tid"));
        when(deviceServices.saveDeviceJwtToken("tid", user.getAccount())).thenReturn(true);

        assertThat(service.demoLogin(DemoRole.Doctor, "10.0.0.1")).isEqualTo("jwt");
        verify(deviceServices).saveDeviceJwtToken("tid", user.getAccount());
    }

    @Test
    @DisplayName("A missing demo account (seeder not run) is a 404, not a 500")
    void demoLogin_missingAccount() {
        when(userDetailsService.loadUserByUsername(anyString()))
                .thenThrow(new UsernameNotFoundException("User not found"));

        assertThatThrownBy(() -> service.demoLogin(DemoRole.Admin, "10.0.0.1"))
                .isInstanceOf(NotFoundException.class);
        verify(jwtTokenProvider, never()).generateToken(any());
    }

    @Test
    @DisplayName("More than the limit per IP in one minute is rejected with 429; other IPs still pass")
    void demoLogin_rateLimitPerIp() {
        CustomUserDetails user = demoUser();
        when(userDetailsService.loadUserByUsername(anyString())).thenReturn(user);
        when(jwtTokenProvider.generateToken(user)).thenReturn(Map.of("token", "jwt", "tokenId", "tid"));

        for (int i = 0; i < 10; i++) {
            service.demoLogin(DemoRole.User, "10.0.0.2");
        }
        assertThatThrownBy(() -> service.demoLogin(DemoRole.User, "10.0.0.2"))
                .isInstanceOf(StatusCodeException.class)
                .extracting("statusCode").isEqualTo(429);
        assertThat(service.demoLogin(DemoRole.User, "10.0.0.3")).isEqualTo("jwt");
    }
}
