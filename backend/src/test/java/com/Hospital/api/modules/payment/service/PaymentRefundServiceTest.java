package com.Hospital.api.modules.payment.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.modules.payment.client.MomoClient;
import com.Hospital.api.modules.payment.entity.PaymentEvent;
import com.Hospital.api.modules.payment.repository.PaymentEventRepository;
import com.Hospital.api.modules.payment.service.impl.PaymentRefundServicesImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentRefundServiceTest {

    @Mock
    private PaymentEventRepository paymentEventRepository;
    @Mock
    private com.Hospital.api.modules.payment.repository.TransactionRepository transactionRepository;
    @Mock
    private MomoClient momoClient;
    @Mock
    private PlatformTransactionManager transactionManager;

    private PaymentRefundServicesImpl service;
    private PaymentEvent late;
    private UUID transactionId;

    @BeforeEach
    void setUp() {
        service = new PaymentRefundServicesImpl(paymentEventRepository, transactionRepository, momoClient, transactionManager);
        transactionId = UUID.randomUUID();
        late = new PaymentEvent();
        late.prePersist();
        late.setProvider("MOMO");
        late.setTransactionId(transactionId);
        late.setProviderTransId("999");
        late.setAmount("61000");
        late.setOutcome("LATE_PAYMENT_NEED_REFUND");
    }

    private void givenLate() {
        when(paymentEventRepository.findByProviderAndOutcomeAndTransactionId(
                "MOMO", "LATE_PAYMENT_NEED_REFUND", transactionId)).thenReturn(List.of(late));
        when(paymentEventRepository.findByIdForUpdate(late.getId())).thenReturn(Optional.of(late));
    }

    @Test
    @DisplayName("A successful refund is recorded and the late payment is marked refunded")
    void refund_success() {
        givenLate();
        when(momoClient.refund("RF" + late.getId(), "RF" + late.getId(), "61000", 999L, "Refund late payment"))
                .thenReturn(new MomoClient.RefundResult(true, 0, "Success", "777", "{}"));

        List<PaymentEvent> result = service.refundTransaction(transactionId);

        assertThat(result).hasSize(1);
        PaymentEvent refund = result.get(0);
        assertThat(refund.getOutcome()).isEqualTo("REFUND_SUCCESS");
        assertThat(refund.getRefundOfEventId()).isEqualTo(late.getId());
        assertThat(refund.getProviderTransId()).isEqualTo("777");
        assertThat(refund.getResultCode()).isEqualTo("0");
        assertThat(refund.getSource()).isEqualTo("REFUND");
        assertThat(late.getOutcome()).isEqualTo("LATE_PAYMENT_REFUNDED");
    }

    @Test
    @DisplayName("A refund MoMo refuses is recorded as failed and the late payment stays refundable")
    void refund_refused() {
        givenLate();
        when(momoClient.refund(any(), any(), any(), eq(999L), any()))
                .thenReturn(new MomoClient.RefundResult(false, 1080, "Window closed", null, "{}"));

        PaymentEvent refund = service.refundTransaction(transactionId).get(0);

        assertThat(refund.getOutcome()).isEqualTo("REFUND_FAILED");
        assertThat(refund.getMessage()).isEqualTo("Window closed");
        assertThat(late.getOutcome()).isEqualTo("LATE_PAYMENT_NEED_REFUND");
    }

    @Test
    @DisplayName("A network error during the refund is recorded as a failed refund event")
    void refund_networkError() {
        givenLate();
        when(momoClient.refund(any(), any(), any(), eq(999L), any()))
                .thenThrow(new StatusCodeException("Cannot reach MoMo: timeout", 502));

        PaymentEvent refund = service.refundTransaction(transactionId).get(0);

        assertThat(refund.getOutcome()).isEqualTo("REFUND_FAILED");
        assertThat(refund.getMessage()).contains("Cannot reach MoMo");
        assertThat(late.getOutcome()).isEqualTo("LATE_PAYMENT_NEED_REFUND");
    }

    @Test
    @DisplayName("A transaction without a late MoMo payment cannot be refunded")
    void refund_nothingToRefund() {
        when(paymentEventRepository.findByProviderAndOutcomeAndTransactionId(any(), any(), any()))
                .thenReturn(List.of());

        assertThatThrownBy(() -> service.refundTransaction(transactionId)).isInstanceOf(NotFoundException.class);
        verify(momoClient, never()).refund(any(), any(), any(), org.mockito.ArgumentMatchers.anyLong(), any());
    }

    @Test
    @DisplayName("An event that was refunded meanwhile is not refunded again")
    void refund_alreadyRefunded() {
        givenLate();
        late.setOutcome("LATE_PAYMENT_REFUNDED");

        assertThatThrownBy(() -> service.refundTransaction(transactionId)).isInstanceOf(BadRequestException.class);
        verify(momoClient, never()).refund(any(), any(), any(), org.mockito.ArgumentMatchers.anyLong(), any());
    }

    @Test
    @DisplayName("The job refunds every waiting late payment and counts the successes")
    void job_refundsPending() {
        when(paymentEventRepository.findTop50ByProviderAndOutcomeOrderByCreatedAtAsc(
                "MOMO", "LATE_PAYMENT_NEED_REFUND")).thenReturn(List.of(late));
        when(paymentEventRepository.findByIdForUpdate(late.getId())).thenReturn(Optional.of(late));
        when(momoClient.refund(any(), any(), any(), eq(999L), any()))
                .thenReturn(new MomoClient.RefundResult(true, 0, "ok", "1", "{}"));

        assertThat(service.refundPendingLatePayments()).isEqualTo(1);

        ArgumentCaptor<PaymentEvent> captor = ArgumentCaptor.forClass(PaymentEvent.class);
        verify(paymentEventRepository, org.mockito.Mockito.times(2)).save(captor.capture());
    }

    @Test
    @DisplayName("The job keeps going when one payment cannot be refunded")
    void job_skipsBadEvent() {
        late.setProviderTransId("not-a-number");
        when(paymentEventRepository.findTop50ByProviderAndOutcomeOrderByCreatedAtAsc(any(), any()))
                .thenReturn(List.of(late));
        when(paymentEventRepository.findByIdForUpdate(late.getId())).thenReturn(Optional.of(late));

        assertThat(service.refundPendingLatePayments()).isZero();
    }

    private com.Hospital.api.modules.payment.entity.Transaction manualRefund() {
        var refund = new com.Hospital.api.modules.payment.entity.Transaction();
        refund.setTransactionId(transactionId);
        refund.setPaymentType(com.Hospital.api.modules.payment.constant.PaymentType.REFUND);
        refund.setStatus(com.Hospital.api.modules.payment.constant.TransactionStatus.PENDING);
        refund.setFailureReason("MANUAL_REFUND_REQUIRED");
        refund.setAmount(new java.math.BigDecimal("50000"));
        return refund;
    }

    @Test
    @DisplayName("Marking a manual refund paid sets it SUCCESS and records an event")
    void markManualRefundPaid() {
        var refund = manualRefund();
        when(transactionRepository.findByIdForUpdate(transactionId)).thenReturn(Optional.of(refund));
        when(paymentEventRepository.save(any(PaymentEvent.class))).thenAnswer(i -> i.getArgument(0));

        var result = service.markManualRefundPaid(transactionId, "cashier@x.vn");

        assertThat(refund.getStatus()).isEqualTo(com.Hospital.api.modules.payment.constant.TransactionStatus.SUCCESS);
        assertThat(result.outcome()).isEqualTo("MANUAL_REFUND_PAID");
        assertThat(result.amount()).isEqualTo("50000");
        assertThat(result.message()).contains("cashier@x.vn");
    }

    @Test
    @DisplayName("A refund that was already paid out, or is not a manual refund, is refused")
    void markManualRefundPaid_refused() {
        var paid = manualRefund();
        paid.setStatus(com.Hospital.api.modules.payment.constant.TransactionStatus.SUCCESS);
        when(transactionRepository.findByIdForUpdate(transactionId)).thenReturn(Optional.of(paid));
        assertThatThrownBy(() -> service.markManualRefundPaid(transactionId, "c"))
                .isInstanceOf(com.Hospital.api.common.exception.ConflictException.class);

        var other = manualRefund();
        other.setPaymentType(com.Hospital.api.modules.payment.constant.PaymentType.BOOKING);
        when(transactionRepository.findByIdForUpdate(transactionId)).thenReturn(Optional.of(other));
        assertThatThrownBy(() -> service.markManualRefundPaid(transactionId, "c"))
                .isInstanceOf(BadRequestException.class);
        verify(paymentEventRepository, never()).save(any());
    }

    @Test
    @DisplayName("Payment events are paged 1-based and can be filtered by outcome")
    void paymentEvents_pagedAndFiltered() {
        var page = new org.springframework.data.domain.PageImpl<>(List.of(late));
        when(paymentEventRepository.findByOutcomeOrderByCreatedAtDesc(eq("LATE_PAYMENT_NEED_REFUND"),
                eq(org.springframework.data.domain.PageRequest.of(1, 5)))).thenReturn(page);
        when(paymentEventRepository.findAllByOrderByCreatedAtDesc(
                eq(org.springframework.data.domain.PageRequest.of(0, 10)))).thenReturn(page);

        var late2 = service.getLatePaymentsNeedingRefund(2, 5);
        var all = service.getPaymentEvents(null, 1, 10);

        assertThat(late2.page()).isEqualTo(2);
        assertThat(late2.items()).hasSize(1);
        assertThat(late2.items().get(0).outcome()).isEqualTo("LATE_PAYMENT_NEED_REFUND");
        assertThat(all.items()).hasSize(1);
    }
}
