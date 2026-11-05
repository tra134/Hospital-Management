package com.Hospital.api.modules.payment.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record WalletInfoResponse(
        String phoneNumber,
        String fullName,
        Instant walletCreatedAt,
        BigDecimal balance,
        BigDecimal totalThisMonth,
        List<TransactionInfoResponse> transactions
) {
}
