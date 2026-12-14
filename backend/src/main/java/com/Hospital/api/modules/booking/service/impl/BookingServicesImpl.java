package com.Hospital.api.modules.booking.service.impl;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.ConflictException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.booking.dto.request.BookingRequest;
import com.Hospital.api.modules.booking.dto.request.NurseCreateBookingRequest;
import com.Hospital.api.modules.booking.dto.response.AccountBookingResponse;
import com.Hospital.api.modules.booking.dto.response.BookingItemResponse;
import com.Hospital.api.modules.booking.dto.response.NurseBookingItemResponse;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.booking.service.IBookingServices;
import com.Hospital.api.modules.examination.dto.response.MedicalRecordItemResponse;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.patient.repository.PatientProfileRepository;
import com.Hospital.api.modules.patient.service.IPatientProfileServices;
import com.Hospital.api.modules.patient.service.IPatientServices;
import com.Hospital.api.modules.payment.constant.Fee;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class BookingServicesImpl implements IBookingServices {
    private static final int MAX_SCHEDULES_PER_BOOKING = 3;
    // Time slots 3 and 7 are the last of the morning/afternoon and accept walk-ins past capacity.
    private static final int OVERFLOW_MORNING_SLOT = 3;
    private static final int OVERFLOW_AFTERNOON_SLOT = 7;

    private final BookingRepository bookingRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final TransactionRepository transactionRepository;
    private final IPatientProfileServices patientProfileServices;
    private final PatientProfileRepository patientProfileRepository;
    private final IPatientServices patientServices;
    private final IScheduleDoctorServices doctorScheduleServices;
    private final IPaymentServices paymentServices;
    private final IAccountServices accountServices;
    private final TransactionTemplate transactionTemplate;
    // How long a MoMo or VNPay payment can be completed after it is created
    @Value("${app.payment.expire-minutes:15}")
    private long expireMinutes;

    public BookingServicesImpl(
            BookingRepository bookingRepository,
            TimeSlotRepository timeSlotRepository,
            TransactionRepository transactionRepository,
            IPatientProfileServices patientProfileServices,
            PatientProfileRepository patientProfileRepository,
            IPatientServices patientServices,
            IScheduleDoctorServices doctorScheduleServices,
            IPaymentServices paymentServices,
            IAccountServices accountServices,
            PlatformTransactionManager transactionManager
    ) {
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.bookingRepository = bookingRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.transactionRepository = transactionRepository;
        this.patientProfileServices = patientProfileServices;
        this.patientProfileRepository = patientProfileRepository;
        this.patientServices = patientServices;
        this.doctorScheduleServices = doctorScheduleServices;
        this.paymentServices = paymentServices;
        this.accountServices = accountServices;
    }

    @Override
    public PaymentResponse createBookingAndPayment(String token, BookingRequest request, String origin) {
        if (request.timeSlotIds().size() > MAX_SCHEDULES_PER_BOOKING) {
            throw new BadRequestException("Maximum 3 doctor schedules per booking");
        }

        // A wallet payment is quick and must succeed or roll back together with the booking.
        if (request.paymentMethod() == PaymentMethod.WALLET) {
            return transactionTemplate.execute(status ->
                    paymentServices.createBookingPaymentUrl(reserveSlots(token, request, origin), request));
        }
        // The slot locks are released when this transaction commits. The MoMo or VNPay link is created
        // afterwards, because a network call must not run while slot rows are locked.
        Transaction transaction = transactionTemplate.execute(status -> reserveSlots(token, request, origin));
        return paymentServices.createBookingPaymentUrl(transaction, request);
    }

    // Locks the slots, checks capacity and creates the pending transaction with its bookings
    private Transaction reserveSlots(String token, BookingRequest request, String origin) {
        PatientProfile patientProfile = patientProfileServices
                .getPatientProfileById(token, request.patientProfileId());

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<TimeSlot> timeSlots = new ArrayList<>();
        List<DoctorSchedule> pickedSchedules = new ArrayList<>();
        // Locked in ascending id order, so two bookings with several slots cannot wait on each other
        for (String timeSlotId : request.timeSlotIds().stream().sorted().toList()) {
            // The lock makes concurrent bookings of this slot wait, so the capacity check below holds
            TimeSlot timeSlot = timeSlotRepository.findByIdForUpdate(timeSlotId)
                    .orElseThrow(() -> new NotFoundException("Time slot not found"));
            DoctorSchedule doctorSchedule = doctorScheduleServices.getDoctorScheduleByTimeSlotId(timeSlotId);

            if (pickedSchedules.contains(doctorSchedule)) {
                throw new BadRequestException("Duplicate doctor schedule");
            }
            for (DoctorSchedule schedule : pickedSchedules) {
                if (schedule.getDoctor().getDepartment().getDepartmentId()
                        == doctorSchedule.getDoctor().getDepartment().getDepartmentId()) {
                    throw new BadRequestException("Duplicate department");
                }
            }
            // Unpaid MoMo and VNPay bookings hold their place until their payment expires
            long pending = bookingRepository.countPendingReservations(
                    timeSlotId, TransactionStatus.PENDING, Instant.now());
            if (timeSlot.getCurrentSlot() + pending >= timeSlot.getMaxSlot()) {
                throw new ConflictException("Doctor schedule is full");
            }
            if (bookingRepository.findByPatientProfileAndTimeSlot_DoctorScheduleAndDeletedIsFalse(
                    patientProfile, doctorSchedule).isPresent()) {
                throw new BadRequestException("Doctor schedule already booked");
            }

            totalAmount = totalAmount.add(BigDecimal.valueOf(doctorSchedule.getMedicalService().getPrice()));
            pickedSchedules.add(doctorSchedule);
            timeSlots.add(timeSlot);
        }

        if (timeSlots.isEmpty()) {
            throw new BadRequestException("No doctor schedule available");
        }

        PaymentMethod paymentMethod = request.paymentMethod();
        Transaction transaction = new Transaction();
        transaction.setAmount(totalAmount);
        transaction.setFee(paymentMethod == PaymentMethod.WALLET
                ? BigDecimal.ZERO
                : paymentMethod == PaymentMethod.VNPAY ? Fee.VNPAY_BOOKING_FEE : Fee.MOMO_BOOKING_FEE);
        transaction.setOrigin(origin);
        transaction.setPaymentType(PaymentType.BOOKING);
        transaction.setAccount(patientProfile.getAccount());
        transaction.setPaymentMethod(paymentMethod.name());
        if (paymentMethod == PaymentMethod.VNPAY || paymentMethod == PaymentMethod.MOMO) {
            // The slots are held from now on, not only after the payment link exists
            transaction.setExpiresAt(Instant.now().plus(expireMinutes, ChronoUnit.MINUTES));
        }
        transactionRepository.save(transaction);

        // Bookings stay soft-deleted until the payment succeeds, which then activates them.
        List<Booking> bookings = new ArrayList<>();
        for (TimeSlot timeSlot : timeSlots) {
            Booking booking = new Booking();
            booking.setServicePrice(BigDecimal.valueOf(timeSlot.getDoctorSchedule().getMedicalService().getPrice()));
            booking.setPatientProfile(patientProfile);
            booking.setTimeSlot(timeSlot);
            booking.setTransaction(transaction);
            booking.setQueueNumber(-1);
            booking.setDeleted(true);
            bookings.add(bookingRepository.save(booking));
        }
        transaction.setBookings(bookings);
        return transaction;
    }

    @Override
    public PaginationResponse<AccountBookingResponse> getBookingsByProfile(
            String token,
            UUID patientProfileId,
            int page,
            int limit
    ) {
        PatientProfile patientProfile = patientProfileServices.getPatientProfileById(token, patientProfileId);

        int safePage = Math.max(page, 0);
        int safeLimit = Math.max(limit, 1);
        Page<Booking> bookingPage = bookingRepository.findByPatientProfileAndDeletedIsFalseOrderByTimeSlot_DateDesc(
                patientProfile, PageRequest.of(safePage, safeLimit));

        return PaginationResponse.<AccountBookingResponse>builder()
                .limit(safeLimit)
                .page(safePage)
                .totalItems((int) bookingPage.getTotalElements())
                .totalPages(bookingPage.getTotalPages())
                .items(List.of(toAccountBooking(patientProfile, bookingPage.getContent())))
                .build();
    }

    @Override
    public List<AccountBookingResponse> getBookings(String token) {
        Account account = accountServices.findAccountByToken(token);
        Pageable pageable = PageRequest.of(0, 15);

        List<AccountBookingResponse> responses = new ArrayList<>();
        for (PatientProfile profile : account.getPatientProfile()) {
            List<Booking> bookings = bookingRepository
                    .findByPatientProfileAndDeletedIsFalseOrderByTimeSlot_DateDesc(profile, pageable)
                    .getContent();
            if (!bookings.isEmpty()) {
                responses.add(toAccountBooking(profile, bookings));
            }
        }
        return responses;
    }

    @Override
    public MedicalRecordItemResponse getBooking(String token, UUID bookingId) {
        Account account = accountServices.findAccountByToken(token);
        Booking booking = bookingRepository.findById(bookingId)
                .filter(b -> !b.isDeleted() && b.getQueueNumber() != -1)
                .orElseThrow(() -> new NotFoundException("Booking not found"));

        Account owner = booking.getPatientProfile().getAccount();
        if (owner == null || !owner.getUserId().equals(account.getUserId())) {
            throw new NotFoundException("Booking not found");
        }
        return MedicalRecordItemResponse.from(booking);
    }

    @Override
    public NurseBookingItemResponse checkBooking(String bookingCode, int roomId) {
        return NurseBookingItemResponse.from(bookingIsValid(bookingCode, roomId));
    }

    @Override
    public Booking bookingIsValid(String bookingCode, int roomId) {
        Booking booking = bookingRepository.findByBookingCodeAndDeletedIsFalse(bookingCode)
                .orElseThrow(() -> new NotFoundException("Booking not found"));

        if (booking.isCancelled()) {
            throw new StatusCodeException("Booking is cancelled", 400);
        }
        // The appointment date is deliberately not checked, so patients can be seen on another day.
        if (booking.getTimeSlot().getDoctorSchedule().getRoom().getRoomId() != roomId) {
            throw new StatusCodeException("Room not valid", 410);
        }
        return booking;
    }

    @Override
    public Map<String, String> checkPatientCode(String identityNumber) {
        Patient patient = patientServices.findPatientByIdentityNumber(identityNumber);
        if (patient == null) {
            throw new NotFoundException("Patient not found");
        }

        Map<String, String> data = new HashMap<>();
        data.put("patientCode", patient.getPatientCode());
        data.put("fullName", patient.getFullName());
        return data;
    }

    @Override
    @Transactional
    public Booking counterNurseCreateBooking(NurseCreateBookingRequest request) {
        PatientProfile patientProfile = patientProfileRepository.findById(request.patientProfileId())
                .orElseThrow(() -> new NotFoundException("Patient profile not found"));
        if (patientProfile.isDeleted() || patientProfile.getPatient() == null) {
            throw new BadRequestException("Patient profile not valid");
        }

        DoctorSchedule doctorSchedule = doctorScheduleServices
                .getDoctorScheduleByIdForBooking(request.doctorScheduleId());
        if (bookingRepository.findByPatientProfileAndTimeSlot_DoctorScheduleAndDeletedIsFalse(
                patientProfile, doctorSchedule).isPresent()) {
            throw new BadRequestException("Doctor schedule already booked");
        }
        // Same lock and the same count of held places as an online booking
        TimeSlot selectedTimeSlot = null;
        for (TimeSlot candidate : doctorSchedule.getTimeSlots().stream()
                .sorted(Comparator.comparingInt(TimeSlot::getTimeId)).toList()) {
            TimeSlot locked = timeSlotRepository.findByIdForUpdate(candidate.getTimeSlotId())
                    .orElseThrow(() -> new NotFoundException("Time slot not found"));
            long pending = bookingRepository.countPendingReservations(
                    locked.getTimeSlotId(), TransactionStatus.PENDING, Instant.now());
            if (locked.getCurrentSlot() + pending < locked.getMaxSlot()
                    || locked.getTimeId() == OVERFLOW_MORNING_SLOT
                    || locked.getTimeId() == OVERFLOW_AFTERNOON_SLOT) {
                selectedTimeSlot = locked;
                break;
            }
        }
        if (selectedTimeSlot == null) {
            throw new ConflictException("Doctor schedule is full");
        }

        BigDecimal price = BigDecimal.valueOf(doctorSchedule.getMedicalService().getPrice());

        Transaction transaction = new Transaction();
        transaction.setAmount(price);
        transaction.setPaymentType(PaymentType.BOOKING);
        transaction.setAccount(patientProfile.getAccount());
        transaction.setPaymentMethod("CASH");
        transactionRepository.save(transaction);
        transaction.setStatus(TransactionStatus.SUCCESS);
        transactionRepository.save(transaction);

        Booking booking = new Booking();
        booking.setPatientProfile(patientProfile);
        booking.setServicePrice(price);
        booking.setTimeSlot(selectedTimeSlot);
        booking.setTransaction(transaction);
        booking.setQueueNumber(selectedTimeSlot.getStartNumber() + selectedTimeSlot.getCurrentSlot());
        booking.setDeleted(false);
        booking.setCancelled(false);
        bookingRepository.save(booking);

        selectedTimeSlot.setCurrentSlot(selectedTimeSlot.getCurrentSlot() + 1);
        timeSlotRepository.save(selectedTimeSlot);

        return booking;
    }

    private AccountBookingResponse toAccountBooking(PatientProfile profile, List<Booking> bookings) {
        return new AccountBookingResponse(
                profile.getFullName(),
                profile.getPatientProfileId(),
                bookings.stream().map(BookingItemResponse::from).toList()
        );
    }
}
