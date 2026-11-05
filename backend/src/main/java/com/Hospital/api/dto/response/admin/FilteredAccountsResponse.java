package com.Hospital.api.dto.response.admin;

import lombok.Builder;

import java.util.List;

@Builder
public record FilteredAccountsResponse(
        List<AccountResponse> accounts,
        int total,
        int page,
        int limit
) {
}