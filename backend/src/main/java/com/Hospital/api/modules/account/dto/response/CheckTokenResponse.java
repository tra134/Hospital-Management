package com.Hospital.api.modules.account.dto.response;

import com.Hospital.api.modules.staff.constant.NurseType;
import lombok.Builder;

import java.time.Instant;
import java.math.BigDecimal;

@Builder
public record CheckTokenResponse(
        boolean valid,
        String role,
        NurseType nurseType,
        String fullName,
        BigDecimal balance,
        String phoneNumber,
        Instant createdAt,
        Integer numberOfProfile,
        String avatar
) {
}