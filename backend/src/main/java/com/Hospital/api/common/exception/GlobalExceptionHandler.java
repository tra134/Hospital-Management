package com.Hospital.api.common.exception;

import com.Hospital.api.common.dto.GeneralResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<GeneralResponse> handleBadRequest(BadRequestException ex) {
        log.warn("Bad request: {}", ex.getMessage());
        return ResponseEntity.badRequest()
                .body(GeneralResponse.builder()
                        .success(false)
                        .message(ex.getMessage())
                        .data(Map.of("errorCode", ex.getStatusCode()))
                        .statusCode(400)
                        .build());
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<GeneralResponse> handleNotFound(NotFoundException ex) {
        log.warn("Not found: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(GeneralResponse.builder()
                        .success(false)
                        .message(ex.getMessage())
                        .data(errorCodeData(ex.getErrorCode()))
                        .statusCode(404)
                        .build());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<GeneralResponse> handleConflict(ConflictException ex) {
        log.warn("Conflict: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(GeneralResponse.builder()
                        .success(false)
                        .message(ex.getMessage())
                        .data(errorCodeData(ex.getErrorCode()))
                        .statusCode(409)
                        .build());
    }

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<GeneralResponse> handleLockTimeout(PessimisticLockingFailureException ex) {
        log.warn("Row lock not acquired: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(GeneralResponse.builder()
                        .success(false)
                        .message("The resource is busy, please try again")
                        .statusCode(409)
                        .build());
    }

    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public ResponseEntity<GeneralResponse> handleNoResource(Exception ex) {
        log.warn("No route: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(GeneralResponse.builder()
                        .success(false)
                        .message("Not found")
                        .statusCode(404)
                        .build());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<GeneralResponse> handleAccessDenied(AccessDeniedException ex) {
        log.warn("Access denied: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(GeneralResponse.builder()
                        .success(false)
                        .message(ex.getMessage())
                        .statusCode(403)
                        .build());
    }

    @ExceptionHandler(org.springframework.security.authorization.AuthorizationDeniedException.class)
    public ResponseEntity<GeneralResponse> handleAuthorizationDenied(
            org.springframework.security.authorization.AuthorizationDeniedException ex) {
        log.warn("Authorization denied: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(GeneralResponse.builder()
                        .success(false)
                        .message(ex.getMessage())
                        .statusCode(403)
                        .build());
    }

    @ExceptionHandler(StatusCodeException.class)
    public ResponseEntity<GeneralResponse> handleStatusCode(StatusCodeException ex) {
        log.warn("Status {}: {}", ex.getStatusCode(), ex.getMessage());
        return ResponseEntity.status(ex.getStatusCode())
                .body(GeneralResponse.builder()
                        .success(false)
                        .message(ex.getMessage())
                        .statusCode(ex.getStatusCode())
                        .build());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<GeneralResponse> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        log.warn("Validation failed: {}", message);
        return ResponseEntity.badRequest()
                .body(GeneralResponse.builder()
                        .success(false)
                        .message(message)
                        .statusCode(400)
                        .build());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<GeneralResponse> handleMissingParam(MissingServletRequestParameterException ex) {
        log.warn("Missing parameter: {}", ex.getParameterName());
        return ResponseEntity.badRequest()
                .body(GeneralResponse.builder()
                        .success(false)
                        .message("Missing required parameter: " + ex.getParameterName())
                        .statusCode(400)
                        .build());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<GeneralResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        log.warn("Invalid value for parameter: {}", ex.getName());
        return ResponseEntity.badRequest()
                .body(GeneralResponse.builder()
                        .success(false)
                        .message("Invalid value for parameter: " + ex.getName())
                        .statusCode(400)
                        .build());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<GeneralResponse> handleHttpMessageNotReadable(HttpMessageNotReadableException ex) {
        String message = "Invalid request body";
        Throwable cause = ex.getMostSpecificCause();
        if (cause != null && cause.getMessage() != null) {
            message = cause.getMessage();
        }
        log.warn("Bad request body: {}", message);
        return ResponseEntity.badRequest()
                .body(GeneralResponse.builder()
                        .success(false)
                        .message(message)
                        .statusCode(400)
                        .build());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<GeneralResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        log.warn("Method not supported: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(GeneralResponse.builder()
                        .success(false)
                        .message("Method not allowed")
                        .statusCode(405)
                        .build());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<GeneralResponse> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException ex) {
        log.warn("Media type not supported: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(GeneralResponse.builder()
                        .success(false)
                        .message("Unsupported media type")
                        .statusCode(415)
                        .build());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<GeneralResponse> handleIllegalArgument(IllegalArgumentException ex) {
        log.warn("Illegal argument: {}", ex.getMessage());
        return ResponseEntity.badRequest()
                .body(GeneralResponse.builder()
                        .success(false)
                        .message(ex.getMessage())
                        .statusCode(400)
                        .build());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<GeneralResponse> handleGeneral(Exception ex) {
        log.error("Unhandled exception: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(GeneralResponse.builder()
                        .success(false)
                        .message("Internal server error")
                        .statusCode(500)
                        .build());
    }

    private static Map<String, Object> errorCodeData(Integer errorCode) {
        return errorCode == null ? null : Map.of("errorCode", errorCode);
    }
}
