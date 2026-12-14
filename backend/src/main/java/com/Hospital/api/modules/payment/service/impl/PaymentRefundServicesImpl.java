package com.Hospital.api.modules.payment.service.impl;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.ConflictException;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.dto.response.PaymentEventResponse;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.modules.payment.client.MomoClient;
import com.Hospital.api.modules.payment.entity.PaymentEvent;
import com.Hospital.api.modules.payment.repository.PaymentEventRepository;
import com.Hospital.api.modules.payment.service.IPaymentRefundServices;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Refunds MoMo payments that arrived after the transaction was already expired or failed. */
@Slf4j
@Service
public class PaymentRefundServicesImpl implements IPaymentRefundServices {
    static final String MOMO = "MOMO";
    static final String NEED_REFUND = "LATE_PAYMENT_NEED_REFUND";
    static final String REFUNDED = "LATE_PAYMENT_REFUNDED";
    static final String REFUND_SUCCESS = "REFUND_SUCCESS";
    static final String REFUND_FAILED = "REFUND_FAILED";
    static final String MANUAL_REFUND_REQUIRED = "MANUAL_REFUND_REQUIRED";
    static final String MANUAL_REFUND_PAID = "MANUAL_REFUND_PAID";

    private final PaymentEventRepository paymentEventRepository;
    private final TransactionRepository transactionRepository;
    private final MomoClient momoClient;
    private final TransactionTemplate transactionTemplate;

    public PaymentRefundServicesImpl(PaymentEventRepository paymentEventRepository,
                                     TransactionRepository transactionRepository,
                                     MomoClient momoClient,
                                     PlatformTransactionManager transactionManager) {
        this.paymentEventRepository = paymentEventRepository;
        this.transactionRepository = transactionRepository;
        this.momoClient = momoClient;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public List<PaymentEvent> refundTransaction(UUID transactionId) {
        List<PaymentEvent> late = paymentEventRepository
                .findByProviderAndOutcomeAndTransactionId(MOMO, NEED_REFUND, transactionId);
        if (late.isEmpty()) {
            throw new NotFoundException("No MoMo payment of this transaction needs a refund");
        }
        List<PaymentEvent> results = new ArrayList<>();
        for (PaymentEvent event : late) {
            results.add(transactionTemplate.execute(status -> refundEvent(event.getId())));
        }
        return results;
    }

    @Override
    @Transactional
    public PaymentEventResponse markManualRefundPaid(UUID refundTransactionId, String paidBy) {
        Transaction refund = transactionRepository.findByIdForUpdate(refundTransactionId)
                .orElseThrow(() -> new NotFoundException("Refund transaction not found"));
        if (refund.getPaymentType() != PaymentType.REFUND
                || !MANUAL_REFUND_REQUIRED.equals(refund.getFailureReason())) {
            throw new BadRequestException("This transaction is not a refund waiting for a manual payout");
        }
        if (refund.getStatus() != TransactionStatus.PENDING) {
            throw new ConflictException("This refund has already been paid out");
        }
        refund.setStatus(TransactionStatus.SUCCESS);
        transactionRepository.save(refund);

        PaymentEvent event = new PaymentEvent();
        event.setProvider("HOSPITAL");
        event.setTransactionId(refund.getTransactionId());
        event.setOrderId(refund.getHospitalAdmission() == null
                ? null : refund.getHospitalAdmission().getHospitalAdmissionCode());
        event.setAmount(refund.getAmount().toPlainString());
        event.setMessage("Cash refund handed to the patient, recorded by " + paidBy);
        event.setSource("SYSTEM");
        event.setOutcome(MANUAL_REFUND_PAID);
        return PaymentEventResponse.from(paymentEventRepository.save(event));
    }

    @Override
    @Transactional(readOnly = true)
    public PaginationResponse<PaymentEventResponse> getPaymentEvents(String outcome, int page, int limit) {
        var pageable = PageRequest.of(Math.max(page - 1, 0), Math.max(limit, 1));
        return toPage(outcome == null || outcome.isBlank()
                ? paymentEventRepository.findAllByOrderByCreatedAtDesc(pageable)
                : paymentEventRepository.findByOutcomeOrderByCreatedAtDesc(outcome.trim(), pageable), page, limit);
    }

    @Override
    @Transactional(readOnly = true)
    public PaginationResponse<PaymentEventResponse> getLatePaymentsNeedingRefund(int page, int limit) {
        return getPaymentEvents(NEED_REFUND, page, limit);
    }

    private static PaginationResponse<PaymentEventResponse> toPage(Page<PaymentEvent> result, int page, int limit) {
        return PaginationResponse.<PaymentEventResponse>builder()
                .page(Math.max(page, 1))
                .limit(Math.max(limit, 1))
                .totalPages(result.getTotalPages())
                .totalItems((int) result.getTotalElements())
                .items(result.getContent().stream().map(PaymentEventResponse::from).toList())
                .build();
    }

    @Override
    public int refundPendingLatePayments() {
        int refunded = 0;
        for (PaymentEvent event : paymentEventRepository
                .findTop50ByProviderAndOutcomeOrderByCreatedAtAsc(MOMO, NEED_REFUND)) {
            try {
                PaymentEvent result = transactionTemplate.execute(status -> refundEvent(event.getId()));
                if (result != null && REFUND_SUCCESS.equals(result.getOutcome())) {
                    refunded++;
                }
            } catch (RuntimeException e) {
                log.warn("Refund of payment event {} was skipped: {}", event.getId(), e.getMessage());
            }
        }
        return refunded;
    }

    // Runs inside a transaction with the event row locked, so the same payment is never refunded twice.
    // The refund order id is derived from the event id, which MoMo also refuses to process twice.
    private PaymentEvent refundEvent(UUID eventId) {
        PaymentEvent late = paymentEventRepository.findByIdForUpdate(eventId)
                .orElseThrow(() -> new NotFoundException("Payment event not found"));
        if (!MOMO.equals(late.getProvider()) || !NEED_REFUND.equals(late.getOutcome())) {
            throw new BadRequestException("This payment does not need a MoMo refund");
        }
        long transId;
        try {
            transId = Long.parseLong(late.getProviderTransId());
        } catch (NumberFormatException e) {
            throw new BadRequestException("The MoMo payment has no valid transId");
        }
        String orderId = "RF" + late.getId();

        MomoClient.RefundResult result;
        try {
            result = momoClient.refund(orderId, orderId, late.getAmount(), transId, "Refund late payment");
        } catch (StatusCodeException e) {
            result = new MomoClient.RefundResult(false, -1, e.getMessage(), null, null);
        }

        PaymentEvent refund = new PaymentEvent();
        refund.setProvider(MOMO);
        refund.setTransactionId(late.getTransactionId());
        refund.setOrderId(orderId);
        refund.setRequestId(orderId);
        refund.setProviderTransId(result.refundTransId());
        refund.setAmount(late.getAmount());
        refund.setResultCode(String.valueOf(result.resultCode()));
        refund.setMessage(result.message());
        refund.setSource("REFUND");
        refund.setRefundOfEventId(late.getId());
        refund.setRawPayload(result.rawPayload());
        refund.setOutcome(result.success() ? REFUND_SUCCESS : REFUND_FAILED);
        paymentEventRepository.save(refund);

        if (result.success()) {
            late.setOutcome(REFUNDED);
            paymentEventRepository.save(late);
        } else {
            log.warn("MoMo refund failed for transaction {}: {} ({})",
                    late.getTransactionId(), result.message(), result.resultCode());
        }
        return refund;
    }
}
