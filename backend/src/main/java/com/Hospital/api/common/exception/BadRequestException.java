package com.Hospital.api.common.exception;

public class BadRequestException extends StatusCodeException {
    public BadRequestException(String message) {
        super(message, 400);
    }

    public BadRequestException(String message,
                               int errorCode) {
        super(message, errorCode);
    }
}