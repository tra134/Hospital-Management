package com.Hospital.api.modules.payment.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record WalletStatisticResponse(
        BigDecimal balance,
        int month,
        int year,
        List<WalletChartResponse> charts,
        List<TransactionInfoResponse> transactions
) {
}
