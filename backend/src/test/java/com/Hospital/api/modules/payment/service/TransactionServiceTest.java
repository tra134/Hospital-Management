package com.Hospital.api.modules.payment.service;

import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.dto.response.FilteredTransactionsResponse;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import com.Hospital.api.modules.payment.service.impl.TransactionServicesImpl;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.schedule.entity.TimeSlot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private IAccountServices accountServices;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private BookingRepository bookingRepository;

    @InjectMocks
    private TransactionServicesImpl transactionServices;

    private Transaction transaction(PaymentType type) {
        Transaction transaction = new Transaction();
        transaction.setTransactionId(UUID.randomUUID());
        transaction.setPaymentType(type);
        return transaction;
    }

    private void givenPage(Transaction... transactions) {
        when(transactionRepository.findByPaymentMethodInAndStatusInAndPaymentTypeInOrderByCreatedAtDesc(
                any(), any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(transactions), PageRequest.of(0, 10), transactions.length));
    }

    @Test
    @DisplayName("Refunded bookings of a whole page are loaded with one query, not one per refund")
    void refundedBookingsAreLoadedTogether() {
        Transaction first = transaction(PaymentType.REFUND);
        Transaction second = transaction(PaymentType.REFUND);
        Booking firstBooking = new Booking();
        firstBooking.setRefundedTransactionId(first.getTransactionId());
        Booking secondBooking = new Booking();
        secondBooking.setRefundedTransactionId(second.getTransactionId());
        givenPage(first, second);
        when(bookingRepository.findByRefundedTransactionIdIn(anyCollection()))
                .thenReturn(List.of(firstBooking, secondBooking));

        FilteredTransactionsResponse result =
                transactionServices.getFilteredTransactionsPagination(0, 10, null, null, null);

        assertThat(result.transactions()).hasSize(2);
        assertThat(result.transactions().get(0).refundedBooking()).isSameAs(firstBooking);
        assertThat(result.transactions().get(1).refundedBooking()).isSameAs(secondBooking);
        verify(bookingRepository, times(1)).findByRefundedTransactionIdIn(anyCollection());
        verify(bookingRepository, never()).findByRefundedTransactionId(any());
    }

    @Test
    @DisplayName("A page without refunds does not query refunded bookings at all")
    void noRefundNoQuery() {
        givenPage(transaction(PaymentType.TOP_UP));

        transactionServices.getFilteredTransactionsPagination(0, 10, null, null, null);

        verify(bookingRepository, never()).findByRefundedTransactionIdIn(anyCollection());
    }

    @Test
    @DisplayName("Bookings of one doctor schedule are counted once per page")
    void queueCountIsCachedPerSchedule() {
        DoctorSchedule schedule = new DoctorSchedule();
        schedule.setDoctorScheduleId(UUID.randomUUID());
        schedule.setDate(java.time.LocalDate.now());
        TimeSlot slot = new TimeSlot();
        slot.setDoctorSchedule(schedule);
        PatientProfile profile = PatientProfile.builder().fullName("An").build();

        Transaction first = transaction(PaymentType.BOOKING);
        first.setBookings(List.of(booking(slot, profile), booking(slot, profile)));
        Transaction second = transaction(PaymentType.BOOKING);
        second.setBookings(List.of(booking(slot, profile)));
        givenPage(first, second);
        when(bookingRepository.countByTimeSlot_DoctorScheduleAndDeletedIsFalseAndQueueNumberGreaterThan(
                eq(schedule), anyInt())).thenReturn(4L);

        FilteredTransactionsResponse result =
                transactionServices.getFilteredTransactionsPagination(0, 10, null, null, null);

        assertThat(result.transactions().get(0).bookings()).hasSize(2);
        assertThat(result.transactions().get(1).bookings()).hasSize(1);
        verify(bookingRepository, times(1))
                .countByTimeSlot_DoctorScheduleAndDeletedIsFalseAndQueueNumberGreaterThan(eq(schedule), anyInt());
    }

    private Booking booking(TimeSlot slot, PatientProfile profile) {
        Booking booking = new Booking();
        booking.setBookingId(UUID.randomUUID());
        booking.setTimeSlot(slot);
        booking.setPatientProfile(profile);
        return booking;
    }
}
