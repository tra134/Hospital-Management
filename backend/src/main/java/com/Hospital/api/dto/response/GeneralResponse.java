package com.Hospital.api.dto.response;

import lombok.Builder;

@Builder
public record GeneralResponse<T>(
        boolean success,
        String message,
        T data,
        int statusCode
) {
}