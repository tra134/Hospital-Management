package com.Hospital.api.modules.payment.dto.response;

import com.Hospital.api.modules.booking.dto.response.BookingResponse;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.examination.dto.response.MedicalTestResponse;
import com.Hospital.api.modules.inpatient.dto.response.DischargeResponse;
import com.Hospital.api.modules.inpatient.dto.response.HospitalAdmissionResponse;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.entity.Transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Admin view of a transaction together with whatever it paid for. */
public record TransactionResponse(
        UUID transactionId,
        BigDecimal amount,
        BigDecimal fee,
        String userName,
        String accountUserName,
        String patientName,
        TransactionStatus status,
        Instant createdAt,
        String paymentMethod,
        String bankCode,
        PaymentType paymentType,
        List<BookingResponse> bookings,
        MedicalTestResponse medicalTestResponse,
        Booking refundedBooking,
        HospitalAdmissionResponse hospitalAdmission,
        DischargeResponse discharge
) {
    private static final String NOT_UPDATED = "Chưa cập nhật";

    public static TransactionResponse from(Transaction transaction,
                                           List<BookingResponse> bookings,
                                           Booking refundedBooking) {
        PaymentType type = transaction.getPaymentType();

        String userName = bookings.isEmpty() ? "" : bookings.get(0).patientProfile().fullName();
        String accountUserName = type == PaymentType.TOP_UP || type == PaymentType.REFUND
                ? (transaction.getAccount() == null ? NOT_UPDATED : transaction.getAccount().getFullName())
                : "";

        HospitalAdmission admission = type == PaymentType.ADVANCE_FEE ? transaction.getHospitalAdmission() : null;

        return new TransactionResponse(
                transaction.getTransactionId(),
                transaction.getAmount(),
                transaction.getFee() == null ? BigDecimal.ZERO : transaction.getFee(),
                userName,
                accountUserName,
                admission == null ? null : admission.getPatientProfile().getFullName(),
                transaction.getStatus(),
                transaction.getCreatedAt(),
                transaction.getPaymentMethod(),
                transaction.getBankCode(),
                type,
                bookings,
                transaction.getMedicalTest() == null ? null : MedicalTestResponse.from(transaction.getMedicalTest()),
                refundedBooking,
                admission == null ? null : HospitalAdmissionResponse.from(admission),
                admission == null || admission.getDischarge() == null
                        ? null : DischargeResponse.from(admission.getDischarge())
        );
    }
}
