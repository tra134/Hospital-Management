package com.Hospital.api.dto.request.nurse;

import com.Hospital.api.dto.response.nurse.HospitalAdmissionResponse;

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
                .map(InVoiceDetailsRequest::add


                        // return new HospitalAdmissionInvoiceRequest(
                        //  generalInfo, safeDetails, provisional, safeAdvance, total, paymentCode
                );
    }
}