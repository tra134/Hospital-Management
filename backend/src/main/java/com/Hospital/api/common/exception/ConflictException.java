package com.Hospital.api.common.exception;

import lombok.Getter;

/** The request is valid but clashes with the current state, for example a slot that is already full. */
@Getter
public class ConflictException extends RuntimeException {

    /** Application error code the client may branch on; null when the message is enough. */
    private final Integer errorCode;

    public ConflictException(String message) {
        super(message);
        this.errorCode = null;
    }

    public ConflictException(String message, int errorCode) {
        super(message);
        this.errorCode = errorCode;
    }
}
