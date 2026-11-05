package com.Hospital.api.dto.request.cashier;

import com.Hospital.api.constant.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CashierPaymentRequest(
        @NotBlank(message = "Payment code is required")
        @Size(max = 50, message = "Payment code must not exceed 50 characters")
        @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Payment code contains invalid characters")
        String paymentCode,

        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod
) {
    public CashierPaymentRequest {
        paymentCode = paymentCode == null ? null : paymentCode.trim();
    }
}