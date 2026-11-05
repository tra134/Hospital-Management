package com.Hospital.api.modules.staff.service;

import com.Hospital.api.dto.request.cashier.CashierPaymentRequest;
import com.Hospital.api.dto.response.PaymentResponse;
import com.Hospital.api.dto.response.cashier.BillDetailsResponse;
import com.Hospital.api.modules.staff.entity.Cashier;

public interface ICashierServices {
    BillDetailsResponse getPaymentDetails(String paymentCode);

    PaymentResponse createPayment(String token,
                                  CashierPaymentRequest request,
                                  String origin);

    Cashier findCashierByToken(String token);
}
