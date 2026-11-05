package com.Hospital.api.modules.account.dto.response;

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