package com.Hospital.api.modules.payment.dto.response;

import com.Hospital.api.modules.payment.constant.PaymentType;

public record WalletChartResponse(PaymentType paymentType, int value) {
}
