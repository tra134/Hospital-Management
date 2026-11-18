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
                        .message("Internal server error: " + ex.getMessage())
                        .statusCode(500)
                        .build());
    }
}
