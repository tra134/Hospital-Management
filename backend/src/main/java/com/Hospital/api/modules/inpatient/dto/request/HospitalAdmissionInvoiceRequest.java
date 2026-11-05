package com.Hospital.api.modules.inpatient.dto.request;

import com.Hospital.api.modules.inpatient.dto.request.InvoiceDetailsRequest;
import com.Hospital.api.modules.inpatient.dto.response.HospitalAdmissionResponse;

import java.math.BigDecimal;
import java.util.List;

public record HospitalAdmissionInvoiceRequest(
        HospitalAdmissionResponse generalInfo,
        List<InvoiceDetailsRequest> details,
        BigDecimal provisionalFee,
        BigDecimal advanceFee,
        BigDecimal totalFee,
        String paymentCode
) {
    /**
     * Builds the invoice and derives the fees from the line items, so they can't be inconsistent.
     */
    public static HospitalAdmissionInvoiceRequest of(
            HospitalAdmissionResponse generalInfo,
            List<InvoiceDetailsRequest> details,
            BigDecimal advanceFee,
            String paymentCode
    ) {
        List<InvoiceDetailsRequest> safeDetails = details != null ? List.copyOf(details) : List.of();
        BigDecimal safeAdvance = advanceFee != null ? advanceFee : BigDecimal.ZERO;

        BigDecimal provisional = safeDetails.stream()
                .map(InvoiceDetailsRequest::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal total = provisional.subtract(safeAdvance);

        return new HospitalAdmissionInvoiceRequest(
                generalInfo, safeDetails, provisional, safeAdvance, total, paymentCode
        );
    }
}