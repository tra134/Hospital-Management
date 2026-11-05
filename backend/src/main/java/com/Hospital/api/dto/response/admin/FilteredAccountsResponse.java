package com.Hospital.api.dto.response.admin;

import com.Hospital.api.dto.response.admin.AccountResponse;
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