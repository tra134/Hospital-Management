package com.Hospital.api.common.dto;

import lombok.Builder;

import java.util.List;

@Builder
public record PaginationResponse<T>(
        int totalPages,
        int totalItems,
        int page,
        int limit,
        List<T> items
) {
}