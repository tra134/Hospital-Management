package com.Hospital.api.modules.payment.service;

import com.Hospital.api.modules.payment.constant.PaymentMethod;
import com.Hospital.api.modules.booking.dto.request.BookingRequest;
import com.Hospital.api.modules.payment.dto.request.PayMedicalTestRequest;
import com.Hospital.api.modules.inpatient.dto.request.HospitalAdmissionInvoiceRequest;
import com.Hospital.api.modules.payment.dto.response.PaymentResponse;
import com.Hospital.api.modules.staff.entity.Cashier;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.payment.entity.Transaction;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

public interface IPaymentServices {
    PaymentResponse vnPayCreatePaymentUrl(BigDecimal amount,
                                          UUID transactionId) throws UnsupportedEncodingException;

    PaymentResponse momoCreatePaymentUrl(BigDecimal amount,
                                         UUID transactionId,
                                         boolean mobile) throws IOException;

    PaymentResponse createBookingPaymentUrl(Transaction transaction,
                                            BookingRequest request);

    PaymentResponse createMedicalTestPaymentUrl(Transaction transaction,
                                                PayMedicalTestRequest request);

    PaymentResponse createHospitalAdmissionPaymentUrl(Transaction transaction,
                                                      PayMedicalTestRequest request);

    PaymentResponse createDischargePaymentUrl(Transaction transaction,
                                              PayMedicalTestRequest request);

    PaymentResponse createTopUpWalletPaymentUrl(Transaction transaction,
                                                PaymentMethod paymentMethod);

    String checkVNPayBookingCallback(Map<String, String> params);

    boolean checkMomoBookingCallback(Map<String, String> params) throws IOException;

    boolean paymentWithWallet(Transaction transaction,
                              String pinCode);

    boolean paymentWithCash(Transaction transaction);

    Transaction createMedicalTestTransaction(PayMedicalTestRequest request,
                                             String origin,
                                             Cashier cashier);

    Transaction createHospitalAdmissionTransaction(PayMedicalTestRequest request,
                                                   String origin,
                                                   Cashier cashier);

    Transaction createDischargeTransaction(PayMedicalTestRequest request,
                                           String origin,
                                           Cashier cashier);

    HospitalAdmissionInvoiceRequest getInvoicesOfHospitalAdmission(
            HospitalAdmission hospitalAdmission
    );
}