package com.Hospital.api.dto.response;

import lombok.Builder;

import java.util.Date;

@Builder
public record CheckBookingRefundResponse(
        String bookingCode,
        String departmentName,
        String doctorName,
        String patientName,
        Date bookingDate,
        double refundAmount,
        boolean isRefundable
) {
}