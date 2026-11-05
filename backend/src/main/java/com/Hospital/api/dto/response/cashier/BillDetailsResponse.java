package com.Hospital.api.dto.response.cashier;

import com.Hospital.api.constant.PaymentType;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Builder
public record BillDetailsResponse(
        String code,
        UUID id,
        String patientName,
        LocalDate patientDateOfBirth,
        String phoneNumber,
        LocalDate issuedDate,
        BigDecimal amount,
        PaymentType paymentType,
        String note
) {
}