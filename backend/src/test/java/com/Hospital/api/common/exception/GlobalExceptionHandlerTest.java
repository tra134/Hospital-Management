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

    @Test
    void notFoundWithErrorCodeKeepsTheCodeInData() {
        ResponseEntity<GeneralResponse> response =
                handler.handleNotFound(new NotFoundException("Prescription item not found", 10024));

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody().statusCode()).isEqualTo(404);
        assertThat(response.getBody().data()).isEqualTo(java.util.Map.of("errorCode", 10024));
    }

    @Test
    void conflictReturns409() {
        ResponseEntity<GeneralResponse> response =
                handler.handleConflict(new ConflictException("Doctor schedule is full"));

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().statusCode()).isEqualTo(409);
        assertThat(response.getBody().message()).isEqualTo("Doctor schedule is full");
    }

    @Test
    void lockTimeoutReturns409() {
        ResponseEntity<GeneralResponse> response = handler.handleLockTimeout(
                new org.springframework.dao.CannotAcquireLockException("lock timeout"));

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().message()).doesNotContain("lock timeout");
    }

    @Test
    void unknownRouteHandlerExceptionReturns404() {
        ResponseEntity<GeneralResponse> response = handler.handleNoResource(
                new org.springframework.web.servlet.NoHandlerFoundException("GET", "/api/nope",
                        new org.springframework.http.HttpHeaders()));

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody().statusCode()).isEqualTo(404);
    }

    @Test
    void wrongHttpMethodReturns405() {
        ResponseEntity<GeneralResponse> response = handler.handleMethodNotSupported(
                new org.springframework.web.HttpRequestMethodNotSupportedException("DELETE"));

        assertThat(response.getStatusCode().value()).isEqualTo(405);
        assertThat(response.getBody().statusCode()).isEqualTo(405);
    }

    @Test
    void unsupportedContentTypeReturns415() {
        ResponseEntity<GeneralResponse> response = handler.handleMediaTypeNotSupported(
                new org.springframework.web.HttpMediaTypeNotSupportedException("text/plain not supported"));

        assertThat(response.getStatusCode().value()).isEqualTo(415);
    }
}
