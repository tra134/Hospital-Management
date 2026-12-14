package com.Hospital.api.modules.notification.constant;

/** What happened, so the client can pick an icon and open the right screen. */
public enum StaffNotificationType {
    MEDICAL_TEST_ORDERED,
    MEDICAL_TEST_RESULT_READY,
    PRESCRIPTION_READY,
    DEPARTMENT_TRANSFER_REQUESTED,
    DEPARTMENT_TRANSFER_ACCEPTED,
    DEPARTMENT_TRANSFER_REJECTED,
    PAYMENT_REQUIRED
}
