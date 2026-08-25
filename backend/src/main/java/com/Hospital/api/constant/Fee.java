package com.Hospital.api.constant;

public final class Fee {

    private Fee() {
        // Prevent anyone from doing: Fee fee = new Fee();
        throw new UnsupportedOperationException("Constant class cannot be instantiated");
    }

    // Hospital & Inpatient Fees (VND)
    public static final double HOSPITAL_ADMISSION_FEE = 3_000_000.0;
    public static final double STANDARD_ROOM_FEE = 100_000.0;
    public static final double VIP_ROOM_FEE = 550_000.0;

    // VNPay Gateway Transaction Fees (VND)
    public static final double VNPAY_BOOKING_FEE = 15_000.0;
    public static final double VNPAY_MEDICAL_TEST_FEE = 1_500.0;
    public static final double VNPAY_TOP_UP_WALLET_FEE = 1_500.0;
    public static final double VNPAY_HOSPITAL_ADMISSION_FEE = 1_500.0;

    // MoMo Gateway Transaction Fees (VND)
    public static final double MOMO_BOOKING_FEE = 15_000.0;
    public static final double MOMO_MEDICAL_TEST_FEE = 1_500.0;
    public static final double MOMO_TOP_UP_WALLET_FEE = 1_500.0;
    public static final double MOMO_HOSPITAL_ADMISSION_FEE = 1_500.0;
}