package com.Hospital.api.modules.booking.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.ConflictException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.booking.dto.request.BookingRequest;
import com.Hospital.api.modules.booking.dto.request.NurseCreateBookingRequest;
import com.Hospital.api.modules.booking.dto.response.AccountBookingResponse;
import com.Hospital.api.modules.patient.entity.Patient;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.booking.service.impl.BookingServicesImpl;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.patient.repository.PatientProfileRepository;
import com.Hospital.api.modules.patient.service.IPatientProfileServices;
import com.Hospital.api.modules.patient.service.IPatientServices;
import com.Hospital.api.modules.payment.constant.PaymentMethod;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.dto.response.PaymentResponse;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import com.Hospital.api.modules.payment.service.IPaymentServices;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.schedule.entity.TimeSlot;
import com.Hospital.api.modules.schedule.repository.TimeSlotRepository;
import com.Hospital.api.modules.schedule.service.IScheduleDoctorServices;
import com.Hospital.api.modules.staff.entity.Doctor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private TimeSlotRepository timeSlotRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private IPatientProfileServices patientProfileServices;
    @Mock
    private PatientProfileRepository patientProfileRepository;
    @Mock
    private IPatientServices patientServices;
    @Mock
    private IScheduleDoctorServices doctorScheduleServices;
    @Mock
    private IPaymentServices paymentServices;
    @Mock
    private IAccountServices accountServices;
    @Mock
    private PlatformTransactionManager transactionManager;

    @InjectMocks
    private BookingServicesImpl bookingServices;

    private PatientProfile profile;

    @BeforeEach
    void setUp() {
        profile = new PatientProfile();
        profile.setPatientProfileId(UUID.randomUUID());
    }

    private DoctorSchedule schedule(int departmentId, double price) {
        Department department = new Department();
        department.setDepartmentId(departmentId);
        Doctor doctor = new Doctor();
        doctor.setDepartment(department);
        MedicalService service = new MedicalService();
        service.setPrice(price);
        DoctorSchedule schedule = new DoctorSchedule();
        schedule.setDoctorScheduleId(UUID.randomUUID());
        schedule.setDoctor(doctor);
        schedule.setMedicalService(service);
        return schedule;
    }

    private TimeSlot slot(String id, DoctorSchedule schedule, int current, int max) {
        TimeSlot slot = new TimeSlot();
        slot.setTimeSlotId(id);
        slot.setDoctorSchedule(schedule);
        slot.setCurrentSlot(current);
        slot.setMaxSlot(max);
        return slot;
    }

    private BookingRequest request(String... slotIds) {
        return new BookingRequest(profile.getPatientProfileId(), List.of(slotIds), PaymentMethod.VNPAY, false, null);
    }

    private void givenSlot(TimeSlot slot) {
        when(timeSlotRepository.findByIdForUpdate(slot.getTimeSlotId())).thenReturn(Optional.of(slot));
        when(doctorScheduleServices.getDoctorScheduleByTimeSlotId(slot.getTimeSlotId()))
                .thenReturn(slot.getDoctorSchedule());
    }

    @Test
    @DisplayName("More than 3 time slots in one booking is rejected")
    void tooManySlots() {
        assertThatThrownBy(() -> bookingServices.createBookingAndPayment("t", request("1", "2", "3", "4"), null))
                .isInstanceOf(BadRequestException.class);
        verify(transactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("A full time slot cannot be booked")
    void fullSlot() {
        when(patientProfileServices.getPatientProfileById("t", profile.getPatientProfileId())).thenReturn(profile);
        givenSlot(slot("a-1", schedule(1, 100), 5, 5));

        assertThatThrownBy(() -> bookingServices.createBookingAndPayment("t", request("a-1"), null))
                .isInstanceOf(ConflictException.class).hasMessageContaining("full");
    }

    @Test
    @DisplayName("A time slot whose free places are all held by unexpired pending payments cannot be booked")
    void slotFullWithPendingPayments() {
        when(patientProfileServices.getPatientProfileById("t", profile.getPatientProfileId())).thenReturn(profile);
        givenSlot(slot("a-1", schedule(1, 100), 3, 5));
        when(bookingRepository.countPendingReservations(eq("a-1"), eq(TransactionStatus.PENDING), any()))
                .thenReturn(2L);

        assertThatThrownBy(() -> bookingServices.createBookingAndPayment("t", request("a-1"), null))
                .isInstanceOf(ConflictException.class).hasMessageContaining("full");
        verify(transactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("A time slot with one place left after pending payments can still be booked")
    void slotWithPendingPaymentsAndRoomLeft() {
        when(patientProfileServices.getPatientProfileById("t", profile.getPatientProfileId())).thenReturn(profile);
        givenSlot(slot("a-1", schedule(1, 100), 3, 5));
        when(bookingRepository.findByPatientProfileAndTimeSlot_DoctorScheduleAndDeletedIsFalse(any(), any()))
                .thenReturn(Optional.empty());
        when(bookingRepository.countPendingReservations(eq("a-1"), eq(TransactionStatus.PENDING), any()))
                .thenReturn(1L);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        bookingServices.createBookingAndPayment("t", request("a-1"), null);

        verify(paymentServices).createBookingPaymentUrl(any(Transaction.class), any(BookingRequest.class));
    }

    @Test
    @DisplayName("Two slots in the same department are rejected")
    void sameDepartment() {
        when(patientProfileServices.getPatientProfileById("t", profile.getPatientProfileId())).thenReturn(profile);
        givenSlot(slot("a-1", schedule(7, 100), 0, 5));
        givenSlot(slot("b-1", schedule(7, 100), 0, 5));

        assertThatThrownBy(() -> bookingServices.createBookingAndPayment("t", request("a-1", "b-1"), null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("department");
    }

    @Test
    @DisplayName("Booking the same schedule twice for one profile is rejected")
    void alreadyBooked() {
        DoctorSchedule schedule = schedule(1, 100);
        when(patientProfileServices.getPatientProfileById("t", profile.getPatientProfileId())).thenReturn(profile);
        givenSlot(slot("a-1", schedule, 0, 5));
        when(bookingRepository.findByPatientProfileAndTimeSlot_DoctorScheduleAndDeletedIsFalse(profile, schedule))
                .thenReturn(Optional.of(new Booking()));

        assertThatThrownBy(() -> bookingServices.createBookingAndPayment("t", request("a-1"), null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("already booked");
    }

    @Test
    @DisplayName("A valid booking sums the prices, adds the gateway fee and keeps bookings pending")
    void createBooking_success() {
        when(patientProfileServices.getPatientProfileById("t", profile.getPatientProfileId())).thenReturn(profile);
        givenSlot(slot("a-1", schedule(1, 150000), 0, 5));
        givenSlot(slot("b-1", schedule(2, 200000), 0, 5));
        when(bookingRepository.findByPatientProfileAndTimeSlot_DoctorScheduleAndDeletedIsFalse(any(), any()))
                .thenReturn(Optional.empty());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));
        PaymentResponse expected = PaymentResponse.vnpay("http://pay");
        when(paymentServices.createBookingPaymentUrl(any(Transaction.class), any(BookingRequest.class)))
                .thenReturn(expected);

        PaymentResponse result = bookingServices.createBookingAndPayment("t", request("a-1", "b-1"), "http://app");

        assertThat(result).isSameAs(expected);
        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(paymentServices).createBookingPaymentUrl(captor.capture(), any(BookingRequest.class));
        Transaction transaction = captor.getValue();
        assertThat(transaction.getAmount()).isEqualByComparingTo(new BigDecimal("350000"));
        assertThat(transaction.getFee()).isEqualByComparingTo(new BigDecimal("15000"));
        assertThat(transaction.getPaymentType()).isEqualTo(PaymentType.BOOKING);
        assertThat(transaction.getOrigin()).isEqualTo("http://app");
        assertThat(transaction.getBookings()).hasSize(2).allMatch(Booking::isDeleted);
    }

    private PatientProfile nurseProfile() {
        PatientProfile nurseProfile = new PatientProfile();
        nurseProfile.setPatientProfileId(UUID.randomUUID());
        nurseProfile.setPatient(new Patient());
        when(patientProfileRepository.findById(nurseProfile.getPatientProfileId()))
                .thenReturn(Optional.of(nurseProfile));
        return nurseProfile;
    }

    @Test
    @DisplayName("Nurse booking is rejected when the profile already has this schedule booked")
    void nurseCreate_alreadyBooked_throwsAndSavesNothing() {
        PatientProfile nurseProfile = nurseProfile();
        DoctorSchedule schedule = schedule(1, 100000);
        when(doctorScheduleServices.getDoctorScheduleByIdForBooking(schedule.getDoctorScheduleId()))
                .thenReturn(schedule);
        when(bookingRepository.findByPatientProfileAndTimeSlot_DoctorScheduleAndDeletedIsFalse(nurseProfile, schedule))
                .thenReturn(Optional.of(new Booking()));

        NurseCreateBookingRequest request =
                new NurseCreateBookingRequest(nurseProfile.getPatientProfileId(), schedule.getDoctorScheduleId());

        assertThatThrownBy(() -> bookingServices.counterNurseCreateBooking(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Doctor schedule already booked");
        verify(transactionRepository, never()).save(any());
        verify(bookingRepository, never()).save(any(Booking.class));
        verify(timeSlotRepository, never()).save(any());
    }

    @Test
    @DisplayName("Nurse booking takes the first free slot, assigns the queue number and consumes the slot")
    void nurseCreate_success_consumesSlot() {
        PatientProfile nurseProfile = nurseProfile();
        DoctorSchedule schedule = schedule(1, 100000);
        TimeSlot first = slot("1-x", schedule, 5, 5);
        first.setTimeId(1);
        TimeSlot second = slot("2-x", schedule, 2, 5);
        second.setTimeId(2);
        second.setStartNumber(10);
        schedule.setTimeSlots(new ArrayList<>(List.of(second, first)));
        when(doctorScheduleServices.getDoctorScheduleByIdForBooking(schedule.getDoctorScheduleId()))
                .thenReturn(schedule);
        when(bookingRepository.findByPatientProfileAndTimeSlot_DoctorScheduleAndDeletedIsFalse(nurseProfile, schedule))
                .thenReturn(Optional.empty());
        when(timeSlotRepository.findByIdForUpdate("1-x")).thenReturn(Optional.of(first));
        when(timeSlotRepository.findByIdForUpdate("2-x")).thenReturn(Optional.of(second));

        Booking booking = bookingServices.counterNurseCreateBooking(
                new NurseCreateBookingRequest(nurseProfile.getPatientProfileId(), schedule.getDoctorScheduleId()));

        assertThat(booking.getTimeSlot()).isSameAs(second);
        assertThat(booking.getQueueNumber()).isEqualTo(12);
        assertThat(second.getCurrentSlot()).isEqualTo(3);
        verify(timeSlotRepository).save(second);
    }

    @Test
    @DisplayName("Bookings by profile clamp a negative page and a zero limit instead of failing")
    void getBookingsByProfile_clampsPagingValues() {
        when(patientProfileServices.getPatientProfileById("t", profile.getPatientProfileId())).thenReturn(profile);
        when(bookingRepository.findByPatientProfileAndDeletedIsFalseOrderByTimeSlot_DateDesc(any(), any(Pageable.class)))
                .thenReturn(new PageImpl<Booking>(List.of()));

        PaginationResponse<AccountBookingResponse> response =
                bookingServices.getBookingsByProfile("t", profile.getPatientProfileId(), -3, 0);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(bookingRepository).findByPatientProfileAndDeletedIsFalseOrderByTimeSlot_DateDesc(any(), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(1);
        assertThat(response.page()).isZero();
        assertThat(response.limit()).isEqualTo(1);
    }

    @Test
    @DisplayName("Checking a cancelled booking fails")
    void bookingIsValid_cancelled() {
        Booking booking = new Booking();
        booking.setCancelled(true);
        when(bookingRepository.findByBookingCodeAndDeletedIsFalse("B1")).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingServices.bookingIsValid("B1", 1)).isInstanceOf(StatusCodeException.class);
    }

    @Test
    @DisplayName("Checking a booking for another room fails")
    void bookingIsValid_wrongRoom() {
        DoctorSchedule schedule = schedule(1, 100);
        Room room = new Room();
        room.setRoomId(5);
        schedule.setRoom(room);
        Booking booking = new Booking();
        booking.setTimeSlot(slot("a-1", schedule, 0, 5));
        when(bookingRepository.findByBookingCodeAndDeletedIsFalse("B1")).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingServices.bookingIsValid("B1", 9)).isInstanceOf(StatusCodeException.class);
        assertThat(bookingServices.bookingIsValid("B1", 5)).isSameAs(booking);
    }

    @Test
    @DisplayName("Unknown booking code throws NotFound")
    void bookingIsValid_unknown() {
        when(bookingRepository.findByBookingCodeAndDeletedIsFalse("X")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookingServices.bookingIsValid("X", 1)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("Nurse booking locks the slot and counts places held by unpaid online bookings")
    void nurseCreate_countsPendingReservations() {
        PatientProfile nurseProfile = nurseProfile();
        DoctorSchedule schedule = schedule(1, 100000);
        TimeSlot first = slot("1-x", schedule, 3, 5);
        first.setTimeId(1);
        TimeSlot second = slot("2-x", schedule, 0, 5);
        second.setTimeId(2);
        schedule.setTimeSlots(new ArrayList<>(List.of(first, second)));
        when(doctorScheduleServices.getDoctorScheduleByIdForBooking(schedule.getDoctorScheduleId()))
                .thenReturn(schedule);
        when(bookingRepository.findByPatientProfileAndTimeSlot_DoctorScheduleAndDeletedIsFalse(nurseProfile, schedule))
                .thenReturn(Optional.empty());
        when(timeSlotRepository.findByIdForUpdate("1-x")).thenReturn(Optional.of(first));
        when(timeSlotRepository.findByIdForUpdate("2-x")).thenReturn(Optional.of(second));
        // 3 paid + 2 waiting for a payment fill the first slot
        when(bookingRepository.countPendingReservations(eq("1-x"), eq(TransactionStatus.PENDING), any()))
                .thenReturn(2L);
        when(bookingRepository.countPendingReservations(eq("2-x"), eq(TransactionStatus.PENDING), any()))
                .thenReturn(0L);

        Booking booking = bookingServices.counterNurseCreateBooking(
                new NurseCreateBookingRequest(nurseProfile.getPatientProfileId(), schedule.getDoctorScheduleId()));

        assertThat(booking.getTimeSlot()).isSameAs(second);
        assertThat(first.getCurrentSlot()).isEqualTo(3);
    }

    @Test
    @DisplayName("Several slots in one booking are locked in ascending id order")
    void createBooking_locksSlotsInIdOrder() {
        when(patientProfileServices.getPatientProfileById("t", profile.getPatientProfileId())).thenReturn(profile);
        givenSlot(slot("a-1", schedule(1, 150000), 0, 5));
        givenSlot(slot("b-1", schedule(2, 200000), 0, 5));
        when(bookingRepository.findByPatientProfileAndTimeSlot_DoctorScheduleAndDeletedIsFalse(any(), any()))
                .thenReturn(Optional.empty());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        bookingServices.createBookingAndPayment("t", request("b-1", "a-1"), null);

        InOrder order = inOrder(timeSlotRepository);
        order.verify(timeSlotRepository).findByIdForUpdate("a-1");
        order.verify(timeSlotRepository).findByIdForUpdate("b-1");
    }

    @Test
    @DisplayName("The VNPay or MoMo link is created after the slot locks are released by the commit")
    void createBooking_linkCreatedAfterCommit() {
        when(patientProfileServices.getPatientProfileById("t", profile.getPatientProfileId())).thenReturn(profile);
        givenSlot(slot("a-1", schedule(1, 150000), 0, 5));
        when(bookingRepository.findByPatientProfileAndTimeSlot_DoctorScheduleAndDeletedIsFalse(any(), any()))
                .thenReturn(Optional.empty());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        bookingServices.createBookingAndPayment("t", request("a-1"), null);

        InOrder order = inOrder(transactionManager, paymentServices);
        order.verify(transactionManager).commit(any());
        order.verify(paymentServices).createBookingPaymentUrl(any(Transaction.class), any(BookingRequest.class));
        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        // The place is held from the moment the slot is reserved, before the link exists
        assertThat(captor.getValue().getExpiresAt()).isNotNull();
    }

    @Test
    @DisplayName("A wallet booking is paid inside the same transaction as the reservation")
    void createBooking_walletPaidBeforeCommit() {
        when(patientProfileServices.getPatientProfileById("t", profile.getPatientProfileId())).thenReturn(profile);
        givenSlot(slot("a-1", schedule(1, 150000), 0, 5));
        when(bookingRepository.findByPatientProfileAndTimeSlot_DoctorScheduleAndDeletedIsFalse(any(), any()))
                .thenReturn(Optional.empty());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));
        BookingRequest wallet = new BookingRequest(
                profile.getPatientProfileId(), List.of("a-1"), PaymentMethod.WALLET, false, "111111");

        bookingServices.createBookingAndPayment("t", wallet, null);

        InOrder order = inOrder(paymentServices, transactionManager);
        order.verify(paymentServices).createBookingPaymentUrl(any(Transaction.class), any(BookingRequest.class));
        order.verify(transactionManager).commit(any());
    }
}
