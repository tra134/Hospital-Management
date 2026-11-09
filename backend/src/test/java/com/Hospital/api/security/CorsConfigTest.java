package com.Hospital.api.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class CorsConfigTest {

    private CorsConfiguration configFor(String origins) {
        CorsConfigurationSource source = CorsConfig.buildSource(origins);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/x");
        request.setServletPath("/api/x");
        return source.getCorsConfiguration(request);
    }

    @Test
    void listedOriginAllowedAndUnlistedRejected() {
        CorsConfiguration config = configFor("http://a.com,http://b.com");

        assertNotNull(config);
        assertEquals("http://a.com", config.checkOrigin("http://a.com"));
        assertNull(config.checkOrigin("http://evil.com"));
    }

    @Test
    void spacesAroundCommasAreTrimmed() {
        CorsConfiguration config = configFor(" http://a.com ,  http://b.com ");

        assertEquals("http://a.com", config.checkOrigin("http://a.com"));
        assertEquals("http://b.com", config.checkOrigin("http://b.com"));
    }
}
