package com.Hospital.api.modules.inpatient.dto.request;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record InvoiceDetailsRequest(
        String serviceName,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal total
) {
    private static final int CURRENCY_SCALE = 0; // VND; use 2 for currencies with minor units

    /**
     * Builds a line item and derives the total, so it can't be inconsistent.
     */
    public static InvoiceDetailsRequest of(String serviceName,
                                           BigDecimal quantity,
                                           BigDecimal unitPrice) {
        BigDecimal safeQuantity = quantity != null ? quantity : BigDecimal.ZERO;
        BigDecimal safeUnitPrice = unitPrice != null ? unitPrice : BigDecimal.ZERO;
        BigDecimal total = safeQuantity
                .multiply(safeUnitPrice)
                .setScale(CURRENCY_SCALE, RoundingMode.HALF_UP);

        return new InvoiceDetailsRequest(serviceName, safeQuantity, safeUnitPrice, total);
    }
}