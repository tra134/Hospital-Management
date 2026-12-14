package com.Hospital.api.modules.account.service;

import com.Hospital.api.modules.account.constant.DemoRole;

public interface IDemoLoginServices {

    /**
     * Signs in as the seeded demo account for the role and returns a JWT, like a normal login.
     * Throws a 429 StatusCodeException when the client IP sends too many demo logins.
     */
    String demoLogin(DemoRole role, String clientIp);
}
