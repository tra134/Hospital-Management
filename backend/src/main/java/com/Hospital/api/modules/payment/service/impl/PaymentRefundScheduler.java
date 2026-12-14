package com.Hospital.api.modules.payment.service.impl;

import com.Hospital.api.modules.payment.service.IPaymentRefundServices;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Optional: refunds late MoMo payments without waiting for an admin. Off unless payment.momo.auto-refund=true. */
@Slf4j
@Component
@ConditionalOnProperty(name = {"app.scheduling.enabled", "payment.momo.auto-refund"}, havingValue = "true")
@RequiredArgsConstructor
public class PaymentRefundScheduler {

    private final IPaymentRefundServices refundServices;

    @Scheduled(fixedDelay = 300000, initialDelay = 60000)
    public void refundLatePayments() {
        int refunded = refundServices.refundPendingLatePayments();
        if (refunded > 0) {
            log.info("Refunded {} late MoMo payments", refunded);
        }
    }
}
