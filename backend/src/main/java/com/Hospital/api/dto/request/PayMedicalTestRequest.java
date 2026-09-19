package com.Hospital.api.dto.request;

import com.Hospital.api.constant.PaymentMethod;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PayMedicalTestRequest(
        @NotBlank(message = "Medical test code is required")
        String medicalTestCode,

        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod,

        String pincode,

        /** True if the request originates from the mobile app (affects payment response shape — deep link vs redirect URL). */
        boolean mobile
) {
}