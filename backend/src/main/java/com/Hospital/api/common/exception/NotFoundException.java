package com.Hospital.api.common.exception;

import lombok.Getter;

@Getter
public class NotFoundException extends RuntimeException {

    /** Application error code the client may branch on; null when the message is enough. */
    private final Integer errorCode;

    public NotFoundException(String message) {
        super(message);
        this.errorCode = null;
    }

    public NotFoundException(String message, int errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public NotFoundException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = null;
    }
}
