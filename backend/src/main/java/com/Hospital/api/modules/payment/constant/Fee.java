package com.Hospital.api.modules.payment.constant;

import java.math.BigDecimal;

public final class Fee {

    private Fee() {
        // Prevent anyone from doing: Fee fee = new Fee();
        throw new UnsupportedOperationException(
                "Constant class cannot be instantiated"
        );
    }

    // Hospital & Inpatient Fees (VND)
    public static final BigDecimal HOSPITAL_ADMISSION_FEE =
            BigDecimal.valueOf(3_000_000);

    public static final BigDecimal STANDARD_ROOM_FEE =
            BigDecimal.valueOf(100_000);

    public static final BigDecimal VIP_ROOM_FEE =
            BigDecimal.valueOf(550_000);

    // VNPay Gateway Transaction Fees (VND)
    public static final BigDecimal VNPAY_BOOKING_FEE =
            BigDecimal.valueOf(15_000);

    public static final BigDecimal VNPAY_MEDICAL_TEST_FEE =
            BigDecimal.valueOf(1_500);

    public static final BigDecimal VNPAY_TOP_UP_WALLET_FEE =
            BigDecimal.valueOf(1_500);

    public static final BigDecimal VNPAY_HOSPITAL_ADMISSION_FEE =
            BigDecimal.valueOf(1_500);

    public static final BigDecimal VNPAY_PRESCRIPTION_FEE =
            BigDecimal.valueOf(1_500);

    // MoMo Gateway Transaction Fees (VND)
    public static final BigDecimal MOMO_BOOKING_FEE =
            BigDecimal.valueOf(15_000);

    public static final BigDecimal MOMO_MEDICAL_TEST_FEE =
            BigDecimal.valueOf(1_500);

    public static final BigDecimal MOMO_TOP_UP_WALLET_FEE =
            BigDecimal.valueOf(1_500);

    public static final BigDecimal MOMO_HOSPITAL_ADMISSION_FEE =
            BigDecimal.valueOf(1_500);

    public static final BigDecimal MOMO_PRESCRIPTION_FEE =
            BigDecimal.valueOf(1_500);
}
