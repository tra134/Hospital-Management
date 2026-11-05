package com.Hospital.api.common.dto;

import lombok.Builder;

@Builder
public record GeneralResponse<T>(
        boolean success,
        String message,
        T data,
        int statusCode
) {
}