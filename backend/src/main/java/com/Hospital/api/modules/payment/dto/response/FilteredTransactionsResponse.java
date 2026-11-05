package com.Hospital.api.modules.payment.dto.response;

import java.util.List;

public record FilteredTransactionsResponse(
        List<TransactionResponse> transactions,
        long total,
        int page,
        int limit
) {
}
