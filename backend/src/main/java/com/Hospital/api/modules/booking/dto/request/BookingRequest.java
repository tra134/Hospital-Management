package com.Hospital.api.modules.booking.dto.request;

import com.Hospital.api.modules.payment.constant.PaymentMethod;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record BookingRequest(
        @NotNull(message = "Patient profile ID is required")
        UUID patientProfileId,

        @NotEmpty(message = "At least one time slot must be selected")
        List<String> timeSlotIds,

        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod,

        boolean mobile,

        String pinCode
) {
    // Compact constructor to handle default value
    public BookingRequest {
        //prevent nullpointerException
        if (timeSlotIds == null) {
            timeSlotIds = List.of();
        }
    }
}