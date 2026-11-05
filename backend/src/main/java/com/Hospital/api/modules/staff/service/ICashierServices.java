package com.Hospital.api.modules.staff.service;

import com.Hospital.api.modules.payment.dto.request.CashierPaymentRequest;
import com.Hospital.api.modules.payment.dto.response.PaymentResponse;
import com.Hospital.api.modules.payment.dto.response.BillDetailsResponse;
import com.Hospital.api.modules.staff.entity.Cashier;

public interface ICashierServices {
    BillDetailsResponse getPaymentDetails(String paymentCode);

    PaymentResponse createPayment(String token,
                                  CashierPaymentRequest request,
                                  String origin);

    Cashier findCashierByToken(String token);
}
