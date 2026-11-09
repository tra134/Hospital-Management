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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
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

        List<TransactionResponse> responses = transactionPage.getContent().stream()
                .map(this::toResponse)
                .toList();

        return new FilteredTransactionsResponse(responses, transactionPage.getTotalElements(), safePage, safeLimit);
    }

    @Override
    public TransactionResponse getTransactionByIdAdmin(UUID transactionId) {
        Transaction transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new NotFoundException("Transaction not found"));
        return toResponse(transaction);
    }

    private TransactionResponse toResponse(Transaction transaction) {
        List<BookingResponse> bookings = transaction.getPaymentType() == PaymentType.BOOKING
                ? toBookingResponses(transaction.getBookings()) : List.of();

        Booking refundedBooking = transaction.getPaymentType() == PaymentType.REFUND
                ? bookingRepository.findByRefundedTransactionId(transaction.getTransactionId()).orElse(null)
                : null;

        return TransactionResponse.from(transaction, bookings, refundedBooking);
    }

    private List<BookingResponse> toBookingResponses(List<Booking> bookings) {
        return bookings.stream().map(booking -> {
            long numberOfBookings = bookingRepository
                    .countByTimeSlot_DoctorScheduleAndDeletedIsFalseAndQueueNumberGreaterThan(
                            booking.getTimeSlot().getDoctorSchedule(), -1);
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
