package com.Hospital.api.modules.payment.dto.request;

import com.Hospital.api.modules.payment.constant.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record TopUpWalletRequest(
        @NotBlank(message = "PIN code is required")
        @Pattern(regexp = "^[0-9]{6}$", message = "PIN code must be 6 digits")
        String pincode,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "1000.0", message = "Top-up amount must be at least 1,000 VND")
        Double amount,

        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod
) {}