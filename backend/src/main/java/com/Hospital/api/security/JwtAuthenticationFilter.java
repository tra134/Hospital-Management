package com.Hospital.api.security;

import io.jsonwebtoken.Claims;
import com.Hospital.api.common.exception.AccessDeniedException;
import com.Hospital.api.modules.account.service.IDeviceServices;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final CustomUserDetailsService userDetailsService;
    private final IDeviceServices deviceServices;

    public JwtAuthenticationFilter(
            JwtTokenProvider jwtTokenProvider,
            CustomUserDetailsService userDetailsService,
            IDeviceServices deviceServices
    ) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.userDetailsService = userDetailsService;
        this.deviceServices = deviceServices;
    }

    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        try {
            String jwt = getJwtFromRequest(request);
            if (jwt != null) {
                // Parse once: the signature check and both claims come from the same parse.
                Claims claims = jwtTokenProvider.parseToken(jwt);
                String tokenId = claims.get("tokenId", String.class);
                if (!deviceServices.checkAuthorizationDevice(tokenId)) {
                    throw new AccessDeniedException("Unauthorized device");
                }

                String userId = claims.getSubject();
                CustomUserDetails userDetails = (CustomUserDetails) userDetailsService.loadUserById(userId);

                UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities()
                );
                authenticationToken.setDetails(userDetails);
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
            }
        } catch (Exception ex) {
            RestAuthenticationEntryPoint.writeUnauthorized(response);
            return;
        }

        filterChain.doFilter(request, response);
    }
}
