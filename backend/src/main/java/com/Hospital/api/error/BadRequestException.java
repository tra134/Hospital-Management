package com.Hospital.api.error;

import lombok.Getter;

@Getter
public class BadRequestException extends RuntimeException {
    private final int errorCode;

    public BadRequestException(String message) {
        super(message);
        this.errorCode = 400; // default HTTP 400
    }

    public BadRequestException(String message, int errorCode) {
        super(message);
        this.errorCode = errorCode;
    }
}