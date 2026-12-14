package com.Hospital.api.modules.payment.service.impl;

import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.booking.dto.response.BookingResponse;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.patient.dto.response.PatientProfileResponse;
import com.Hospital.api.modules.payment.constant.PaymentMethod;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.dto.response.FilteredTransactionsResponse;
import com.Hospital.api.modules.payment.dto.response.TransactionInfoResponse;
import com.Hospital.api.modules.payment.dto.response.TransactionResponse;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import com.Hospital.api.modules.payment.service.ITransactionServices;
import com.Hospital.api.modules.schedule.dto.response.DoctorScheduleRoomResponse;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class TransactionServicesImpl implements ITransactionServices {
    private final IAccountServices accountServices;
    private final TransactionRepository transactionRepository;
    private final BookingRepository bookingRepository;

    public TransactionServicesImpl(
            IAccountServices accountServices,
            TransactionRepository transactionRepository,
            BookingRepository bookingRepository
    ) {
        this.accountServices = accountServices;
        this.transactionRepository = transactionRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    public TransactionInfoResponse getTransactionById(String token, UUID transactionId) {
        Account account = accountServices.findAccountByToken(token);

        return transactionRepository.findById(transactionId)
                .filter(transaction -> transaction.getAccount() != null
                        && transaction.getAccount().getUserId().equals(account.getUserId()))
                .map(TransactionInfoResponse::from)
                .orElse(null);
    }

    @Override
    public FilteredTransactionsResponse getFilteredTransactionsPagination(
            int page,
            int limit,
            List<String> transactionPayment,
            List<TransactionStatus> transactionStatus,
            List<PaymentType> paymentTypes
    ) {
        int safePage = Math.max(page, 0);
        int safeLimit = Math.max(limit, 1);
        // A missing filter means "everything", not "nothing".
        List<String> methods = isEmpty(transactionPayment)
                ? Arrays.stream(PaymentMethod.values()).map(Enum::name).toList() : transactionPayment;
        List<TransactionStatus> statuses = isEmpty(transactionStatus)
                ? List.of(TransactionStatus.values()) : transactionStatus;
        List<PaymentType> types = isEmpty(paymentTypes) ? List.of(PaymentType.values()) : paymentTypes;

        Page<Transaction> transactionPage = transactionRepository
                .findByPaymentMethodInAndStatusInAndPaymentTypeInOrderByCreatedAtDesc(
                        methods, statuses, types, PageRequest.of(safePage, safeLimit));

        Map<UUID, Booking> refundedBookings = refundedBookingsOf(transactionPage.getContent());
        Map<UUID, Long> queueCounts = new HashMap<>();
        List<TransactionResponse> responses = transactionPage.getContent().stream()
                .map(transaction -> toResponse(transaction, refundedBookings, queueCounts))
                .toList();

        return new FilteredTransactionsResponse(responses, transactionPage.getTotalElements(), safePage, safeLimit);
    }

    @Override
    public TransactionResponse getTransactionByIdAdmin(UUID transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new NotFoundException("Transaction not found"));
        return toResponse(transaction, refundedBookingsOf(List.of(transaction)), new HashMap<>());
    }

    // One query for the refunded bookings of all REFUND transactions on the page
    private Map<UUID, Booking> refundedBookingsOf(List<Transaction> transactions) {
        List<UUID> refundIds = transactions.stream()
                .filter(transaction -> transaction.getPaymentType() == PaymentType.REFUND)
                .map(Transaction::getTransactionId)
                .toList();
        if (refundIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, Booking> byTransaction = new HashMap<>();
        bookingRepository.findByRefundedTransactionIdIn(refundIds)
                .forEach(booking -> byTransaction.putIfAbsent(booking.getRefundedTransactionId(), booking));
        return byTransaction;
    }

    private TransactionResponse toResponse(Transaction transaction,
                                           Map<UUID, Booking> refundedBookings,
                                           Map<UUID, Long> queueCounts) {
        List<BookingResponse> bookings = transaction.getPaymentType() == PaymentType.BOOKING
                ? toBookingResponses(transaction.getBookings(), queueCounts) : List.of();

        Booking refundedBooking = transaction.getPaymentType() == PaymentType.REFUND
                ? refundedBookings.get(transaction.getTransactionId())
                : null;

        return TransactionResponse.from(transaction, bookings, refundedBooking);
    }

    private List<BookingResponse> toBookingResponses(List<Booking> bookings, Map<UUID, Long> queueCounts) {
        return bookings.stream().map(booking -> {
            DoctorSchedule schedule = booking.getTimeSlot().getDoctorSchedule();
            long numberOfBookings = queueCounts.computeIfAbsent(schedule.getDoctorScheduleId(), id -> bookingRepository
                    .countByTimeSlot_DoctorScheduleAndDeletedIsFalseAndQueueNumberGreaterThan(schedule, -1));
            return BookingResponse.from(
                    booking,
                    PatientProfileResponse.detailed(booking.getPatientProfile()),
                    DoctorScheduleRoomResponse.from(booking.getTimeSlot().getDoctorSchedule(), numberOfBookings)
            );
        }).toList();
    }

    private static boolean isEmpty(List<?> list) {
        return list == null || list.isEmpty();
    }
}
