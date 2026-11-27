package com.Hospital.api.modules.payment.service.impl;

import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/** Fails MoMo and VNPay payments that were not completed in time, which frees their time slots. */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true")
@RequiredArgsConstructor
public class PaymentExpiryScheduler {

    private final TransactionRepository transactionRepository;

    @Scheduled(fixedRate = 30000)
    @Transactional
    public void expirePendingPayments() {
        List<Transaction> expired = transactionRepository.findByStatusAndDeletedIsFalseAndExpiresAtBefore(
                TransactionStatus.PENDING, Instant.now());
        for (Transaction transaction : expired) {
            transaction.setStatus(TransactionStatus.FAILED);
            transaction.setFailureReason("EXPIRED");
        }
        transactionRepository.saveAll(expired);
        if (!expired.isEmpty()) {
            log.info("Expired {} pending payments", expired.size());
        }
    }
}
