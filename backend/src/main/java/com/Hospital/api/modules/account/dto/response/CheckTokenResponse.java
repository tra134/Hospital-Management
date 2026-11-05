package com.Hospital.api.modules.account.dto.response;

import com.Hospital.api.modules.staff.constant.NurseType;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.Date;

@Builder
public record CheckTokenResponse(
        boolean valid,
        String role,
        NurseType nurseType,
        String fullName,
        BigDecimal balance,
        String phoneNumber,
        Date createdAt,
        Integer numberOfProfile,
        String avatar
) {
}