package com.Hospital.api.modules.account.service.impl;

import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.modules.account.constant.DemoRole;
import com.Hospital.api.modules.account.service.IDemoLoginServices;
import com.Hospital.api.modules.account.service.IDeviceServices;
import com.Hospital.api.security.CustomUserDetails;
import com.Hospital.api.security.CustomUserDetailsService;
import com.Hospital.api.security.JwtTokenProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Demo login. Only exists when app.demo.enabled=true; never enable it on a real deployment. */
@Slf4j
@Service
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
// Never in production, even if APP_DEMO_ENABLED is set there by mistake
@Profile("!prod")
public class DemoLoginServicesImpl implements IDemoLoginServices {

    static final int MAX_LOGINS_PER_WINDOW = 10;
    private static final long WINDOW_MS = 60_000;
    private static final int MAX_TRACKED_IPS = 10_000;

    private record Window(long startMs, int count) {
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final CustomUserDetailsService userDetailsService;
    private final JwtTokenProvider jwtTokenProvider;
    private final IDeviceServices deviceServices;

    public DemoLoginServicesImpl(
            CustomUserDetailsService userDetailsService,
            JwtTokenProvider jwtTokenProvider,
            IDeviceServices deviceServices
    ) {
        this.userDetailsService = userDetailsService;
        this.jwtTokenProvider = jwtTokenProvider;
        this.deviceServices = deviceServices;
    }

    @Override
    public String demoLogin(DemoRole role, String clientIp) {
        if (!allow(clientIp)) {
            log.warn("Demo login rate limit hit from {}", clientIp);
            throw new StatusCodeException(
                    "Too many demo logins, try again later",
                    HttpStatus.TOO_MANY_REQUESTS.value()
            );
        }

        CustomUserDetails userDetails;
        try {
            userDetails = (CustomUserDetails) userDetailsService.loadUserByUsername(role.email());
        } catch (UsernameNotFoundException e) {
            throw new NotFoundException("Demo account not found");
        }

        Map<String, String> result = jwtTokenProvider.generateToken(userDetails);
        if (!deviceServices.saveDeviceJwtToken(result.get("tokenId"), userDetails.getAccount())) {
            log.warn("Failed to save device JWT token for demo account {}", role);
        }
        log.info("Demo login as {} from {}", role, clientIp);
        return result.get("token");
    }

    /** Fixed window per IP: at most MAX_LOGINS_PER_WINDOW logins per minute. */
    private boolean allow(String clientIp) {
        long now = System.currentTimeMillis();
        if (windows.size() > MAX_TRACKED_IPS) {
            windows.clear();
        }
        Window window = windows.merge(clientIp, new Window(now, 1), (old, fresh) ->
                now - old.startMs() < WINDOW_MS ? new Window(old.startMs(), old.count() + 1) : fresh);
        return window.count() <= MAX_LOGINS_PER_WINDOW;
    }
}
