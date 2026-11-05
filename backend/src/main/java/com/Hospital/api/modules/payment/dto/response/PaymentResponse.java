package com.Hospital.api.modules.payment.dto.response;

import com.Hospital.api.modules.payment.constant.PaymentMethod;

public sealed interface PaymentResponse permits
        PaymentResponse.RedirectPayment,
        PaymentResponse.DeepLinkPayment,
        PaymentResponse.DirectPayment {

    PaymentMethod paymentMethod();

    record RedirectPayment(PaymentMethod paymentMethod, String paymentUrl) implements PaymentResponse {
    }

    record DeepLinkPayment(PaymentMethod paymentMethod, String deepLink) implements PaymentResponse {
    }

    record DirectPayment(PaymentMethod paymentMethod, boolean success) implements PaymentResponse {
    }

    // ── Factory methods: each hardcodes its own PaymentMethod, so callers
    //    can't accidentally mismatch a payment method with the wrong shape. ──

    static PaymentResponse vnpay(String paymentUrl) {
        return new RedirectPayment(PaymentMethod.VNPAY, paymentUrl);
    }

    static PaymentResponse momo(String deepLink) {
        return new DeepLinkPayment(PaymentMethod.MOMO, deepLink);
    }

    static PaymentResponse wallet(boolean success) {
        return new DirectPayment(PaymentMethod.WALLET, success);
    }

    static PaymentResponse cash(boolean success) {
        return new DirectPayment(PaymentMethod.CASH, success);
    }
}