package com.Hospital.api.modules.payment.dto.request;

import com.Hospital.api.modules.payment.constant.PaymentMethod;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Builder;

@Builder
public record PayMedicalTestRequest(
        @NotBlank(message = "Reference code is required")
        String referenceCode,

        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod,

        @Pattern(regexp = "^\\d{4,6}$", message = "PIN code must be 4 to 6 digits")
        String pinCode, // required only when paymentMethod == WALLET

        /** True if the request originates from the mobile app (affects payment response shape — deep link vs redirect URL). */
        boolean mobile
) {
    @AssertTrue(message = "PIN code is required for wallet payments")
    public boolean isPinCodeValidForMethod() {
        return paymentMethod != PaymentMethod.WALLET || (pinCode != null && !pinCode.isBlank());
    }
}