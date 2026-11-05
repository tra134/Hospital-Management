package com.Hospital.api.dto.response;

import lombok.Builder;

import java.time.LocalDate;

@Builder
public record CheckBookingRefundResponse(
        String bookingCode,
        String departmentName,
        String doctorName,
        String patientName,
        LocalDate bookingDate,
        double refundAmount,
        boolean isRefundable
) {
}