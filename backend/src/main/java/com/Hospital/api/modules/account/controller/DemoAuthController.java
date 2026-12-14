package com.Hospital.api.modules.account.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.account.dto.request.DemoLoginRequest;
import com.Hospital.api.modules.account.service.IDemoLoginServices;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * One-click demo login. The endpoint is only registered when app.demo.enabled=true
 * (APP_DEMO_ENABLED); with the default false it does not exist.
 */
@RestController
@RequestMapping("/api/auth")
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
// Never in production, even if APP_DEMO_ENABLED is set there by mistake
@Profile("!prod")
public class DemoAuthController {

    private final IDemoLoginServices demoLoginServices;

    public DemoAuthController(IDemoLoginServices demoLoginServices) {
        this.demoLoginServices = demoLoginServices;
    }

    @PostMapping("/demo-login")
    public ResponseEntity<GeneralResponse> demoLogin(
            @RequestBody @Valid DemoLoginRequest request,
            HttpServletRequest httpRequest
    ) {
        String token = demoLoginServices.demoLogin(request.role(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(GeneralResponse.ok("Login success", token));
    }
}
