package com.Hospital.api.common.exception;

import com.Hospital.api.common.dto.GeneralResponse;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @SuppressWarnings("unused")
    private void sample(UUID id) {
    }

    @Test
    void typeMismatchReturns400() throws Exception {
        MethodParameter parameter = new MethodParameter(
                getClass().getDeclaredMethod("sample", UUID.class), 0);
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "not-a-uuid", UUID.class, "id", parameter, new IllegalArgumentException("bad"));

        ResponseEntity<GeneralResponse> response = handler.handleTypeMismatch(ex);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().statusCode()).isEqualTo(400);
        assertThat(response.getBody().message()).contains("id");
    }

    @Test
    void authorizationDeniedReturns403() {
        ResponseEntity<GeneralResponse> response =
                handler.handleAuthorizationDenied(new AuthorizationDeniedException("Access Denied"));

        assertThat(response.getStatusCode().value()).isEqualTo(403);
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().statusCode()).isEqualTo(403);
    }

    @Test
    void unknownPathReturns404() {
        ResponseEntity<GeneralResponse> response = handler.handleNoResource(
                new NoResourceFoundException(HttpMethod.GET, "/api/medical-tests/results/", "api/medical-tests/results/"));

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().statusCode()).isEqualTo(404);
    }

    @Test
    void unexpectedExceptionReturns500WithoutDetails() {
        ResponseEntity<GeneralResponse> response =
                handler.handleGeneral(new RuntimeException("secret detail"));

        assertThat(response.getStatusCode().value()).isEqualTo(500);
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().message()).doesNotContain("secret detail");
    }
}
