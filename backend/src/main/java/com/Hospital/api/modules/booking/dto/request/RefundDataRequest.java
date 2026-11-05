package com.Hospital.api.modules.booking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record RefundDataRequest(
        @NotBlank(message = "Booking code is required")
        String bookingCode,

        @NotBlank(message = "Refund reason is required")
        @Size(max = 500, message = "Refund reason cannot exceed 500 characters")
        String refundReason
) {
}
