package com.Hospital.api.security;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IDeviceServices;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtTokenProvider tokenProvider;
    @Mock
    private CustomUserDetailsService userDetailsService;
    @Mock
    private IDeviceServices deviceServices;
    @Mock
    private FilterChain chain;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private JwtAuthenticationFilter filter() {
        return new JwtAuthenticationFilter(tokenProvider, userDetailsService, deviceServices);
    }

    private MockHttpServletRequest bearer(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        return request;
    }

    @Test
    @DisplayName("A valid token is parsed once and the account becomes the principal")
    void validToken_parsedOnce() throws Exception {
        UUID userId = UUID.randomUUID();
        Claims claims = mock(Claims.class);
        when(claims.get("tokenId", String.class)).thenReturn("tid");
        when(claims.getSubject()).thenReturn(userId.toString());
        when(tokenProvider.parseToken("jwt")).thenReturn(claims);
        when(deviceServices.checkAuthorizationDevice("tid")).thenReturn(true);
        Account account = new Account();
        account.setUserId(userId);
        CustomUserDetails details = new CustomUserDetails(account, "x");
        when(userDetailsService.loadUserById(userId.toString())).thenReturn(details);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter().doFilter(bearer("jwt"), response, chain);

        verify(tokenProvider, times(1)).parseToken("jwt");
        verify(tokenProvider, never()).validateToken(any());
        verify(chain).doFilter(any(), any());
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isSameAs(details);
    }

    @Test
    @DisplayName("A revoked device gets a 401 GeneralResponse with data, not result")
    void revokedDevice_401WithDataField() throws Exception {
        Claims claims = mock(Claims.class);
        when(claims.get("tokenId", String.class)).thenReturn("tid");
        when(tokenProvider.parseToken("jwt")).thenReturn(claims);
        when(deviceServices.checkAuthorizationDevice("tid")).thenReturn(false);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter().doFilter(bearer("jwt"), response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString())
                .contains("\"success\":false")
                .contains("\"data\":\"Please login again!\"")
                .contains("\"statusCode\":401")
                .doesNotContain("\"result\"");
        verify(chain, never()).doFilter(any(), any());
        verifyNoInteractions(userDetailsService);
    }

    @Test
    @DisplayName("A request without a token passes on unauthenticated")
    void noToken_passesThrough() throws Exception {
        filter().doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain);

        verify(chain).doFilter(any(), any());
        verifyNoInteractions(tokenProvider, deviceServices);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    @DisplayName("A bad signature is a 401")
    void badToken_401() throws Exception {
        when(tokenProvider.parseToken("bad")).thenThrow(new io.jsonwebtoken.MalformedJwtException("bad"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter().doFilter(bearer("bad"), response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        verify(chain, never()).doFilter(any(), any());
    }
}
