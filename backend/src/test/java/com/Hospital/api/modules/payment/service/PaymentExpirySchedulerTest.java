package com.Hospital.api.modules.payment.service;

import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import com.Hospital.api.modules.payment.service.impl.PaymentExpiryScheduler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentExpirySchedulerTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Test
    @DisplayName("Pending transactions past their expiry become FAILED with reason EXPIRED")
    void expiresPendingPayments() {
        PaymentExpiryScheduler scheduler = new PaymentExpiryScheduler(transactionRepository);
        Transaction a = new Transaction();
        a.setStatus(TransactionStatus.PENDING);
        Transaction b = new Transaction();
        b.setStatus(TransactionStatus.PENDING);
        List<Transaction> expired = List.of(a, b);
        when(transactionRepository.findByStatusAndDeletedIsFalseAndExpiresAtBefore(
                eq(TransactionStatus.PENDING), any(Instant.class))).thenReturn(expired);

        scheduler.expirePendingPayments();

        assertThat(expired).allSatisfy(transaction -> {
            assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.FAILED);
            assertThat(transaction.getFailureReason()).isEqualTo("EXPIRED");
        });
        verify(transactionRepository).saveAll(expired);
    }

    @Test
    @DisplayName("Only pending transactions whose expiry is before now are queried")
    void queriesPendingBeforeNow() {
        PaymentExpiryScheduler scheduler = new PaymentExpiryScheduler(transactionRepository);
        when(transactionRepository.findByStatusAndDeletedIsFalseAndExpiresAtBefore(any(), any())).thenReturn(List.of());

        Instant before = Instant.now();
        scheduler.expirePendingPayments();
        Instant after = Instant.now();

        ArgumentCaptor<Instant> captor = ArgumentCaptor.forClass(Instant.class);
        verify(transactionRepository).findByStatusAndDeletedIsFalseAndExpiresAtBefore(
                eq(TransactionStatus.PENDING), captor.capture());
        assertThat(captor.getValue()).isBetween(before, after);
    }

    @Test
    @DisplayName("The job runs only when scheduling is enabled")
    void conditionalOnSchedulingProperty() {
        ConditionalOnProperty condition = PaymentExpiryScheduler.class.getAnnotation(ConditionalOnProperty.class);
        assertThat(condition).isNotNull();
        assertThat(condition.name()).containsExactly("app.scheduling.enabled");
        assertThat(condition.havingValue()).isEqualTo("true");
    }
}
