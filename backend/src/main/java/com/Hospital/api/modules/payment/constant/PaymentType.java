package com.Hospital.api.modules.payment.constant;

public enum PaymentType {
    BOOKING,
    MEDICAL_TEST,
    TOP_UP,
    REFUND,
    ADVANCE_FEE,
    DISCHARGE,
    // Appended last: the column stores the ordinal
    PRESCRIPTION
}
