package com.Hospital.api.common.dto;

import lombok.Builder;

@Builder
public record GeneralResponse<T>(
        boolean success,
        String message,
        T data,
        int statusCode
) {
    /** Successful response with HTTP 200 in the body, the shape every controller returns. */
    public static <T> GeneralResponse<T> ok(String message, T data) {
        return new GeneralResponse<>(true, message, data, 200);
    }
}