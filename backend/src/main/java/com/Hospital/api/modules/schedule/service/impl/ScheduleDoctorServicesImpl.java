package com.Hospital.api.modules.schedule.service.impl;

import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.examination.constant.MedicalExamState;
import com.Hospital.api.modules.notification.constant.NotificationState;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.constant.ScheduleType;
import com.Hospital.api.modules.schedule.dto.response.DoctorScheduleItemResponse;
import com.Hospital.api.modules.schedule.dto.response.DoctorScheduleListsResponse;
import com.Hospital.api.modules.schedule.dto.response.InvalidDateResponse;
import com.Hospital.api.modules.examination.dto.response.MedicalExaminationRecordItemResponse;
import com.Hospital.api.modules.schedule.dto.response.ScheduleRoomItemResponse;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.notification.entity.Notification;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.schedule.entity.TimeSlot;
import com.Hospital.api.modules.account.repository.AccountRepository;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.staff.repository.DoctorRepository;
import com.Hospital.api.modules.schedule.repository.DoctorScheduleRepository;
import com.Hospital.api.modules.examination.repository.MedicalExaminationRepository;
import com.Hospital.api.modules.notification.repository.NotificationRepository;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import com.Hospital.api.integration.firebase.IFirebaseServices;
import com.Hospital.api.modules.organization.service.IMedicalServiceServices;
import com.Hospital.api.modules.organization.service.IRoomServices;
import com.Hospital.api.modules.schedule.service.IScheduleDoctorServices;
import com.Hospital.api.modules.schedule.service.ITimeSlotServices;
import com.Hospital.api.modules.schedule.dto.request.CreateDoctorScheduleRequest;
import com.Hospital.api.modules.schedule.dto.request.UpdateDoctorScheduleRequest;
import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.schedule.dto.response.ScheduleRoomHeadDoctorResponse;
import com.Hospital.api.modules.staff.dto.response.ActiveDoctorResponse;
import com.Hospital.api.modules.schedule.dto.response.DoctorScheduleRoomResponse;
import com.Hospital.api.modules.booking.dto.response.QueueBookingItem;
import com.Hospital.api.modules.booking.dto.response.QueueBookingResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.Hospital.api.modules.schedule.constant.ScheduleSession.*;

@Slf4j
@Service
public class ScheduleDoctorServicesImpl implements IScheduleDoctorServices {

    // TODO: move to a Clock bean so tests can control "today" and the zone lives in one place.
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Comparator<DoctorSchedule> TIME_TABLE_ORDER =
            Comparator.comparing(DoctorSchedule::getDate).thenComparing(DoctorSchedule::getScheduleSession);

    private final IDoctorServices doctorServices;
    private final IMedicalServiceServices medicalServiceServices;
    private final IRoomServices roomServices;
    private final DoctorScheduleRepository doctorScheduleRepository;
    private final DoctorRepository doctorRepository;
    private final MedicalExaminationRepository examinationRepository;
    private final BookingRepository bookingRepository;
    private final ITimeSlotServices timeSlotServices;
    private final NotificationRepository notificationRepository;
    private final AccountRepository accountRepository;
    private final IFirebaseServices firebaseServices;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ScheduleDoctorServicesImpl(
            IDoctorServices doctorServices,
            IMedicalServiceServices medicalServiceServices,
            IRoomServices roomServices,
            DoctorScheduleRepository doctorScheduleRepository,
            MedicalExaminationRepository examinationRepository,
            BookingRepository bookingRepository,
            ITimeSlotServices timeSlotServices,
            NotificationRepository notificationRepository,
            AccountRepository accountRepository,
            IFirebaseServices firebaseServices,
            DoctorRepository doctorRepository
    ) {
        this.doctorServices = doctorServices;
        this.medicalServiceServices = medicalServiceServices;
        this.roomServices = roomServices;
        this.doctorScheduleRepository = doctorScheduleRepository;
        this.examinationRepository = examinationRepository;
        this.bookingRepository = bookingRepository;
        this.timeSlotServices = timeSlotServices;
        this.notificationRepository = notificationRepository;
        this.accountRepository = accountRepository;
        this.firebaseServices = firebaseServices;
        this.doctorRepository = doctorRepository;
    }

    @Override
    public List<DoctorSchedule> createDoctorSchedule(String authorization,
                                                     CreateDoctorScheduleRequest request) {
        Doctor headDoctor = getHeadDoctor(authorization);
        Department department = headDoctor.getDepartment();

        Doctor doctor = doctorServices.getDoctorById(request.doctorId());
        if (doctor.getDepartment().getDepartmentId() != department.getDepartmentId()) {
            throw new BadRequestException("Doctor is not in your department");
        }

        MedicalService medicalService = medicalServiceServices.findMedicalServiceById(request.medicalServiceId());
        if (medicalService.getDepartment().getDepartmentId() != department.getDepartmentId()) {
            throw new BadRequestException("Medical service is not in your department");
        }

        List<DoctorSchedule> doctorSchedules = new ArrayList<>();
        addScheduleRangeForDates(doctorSchedules, request.morningDates(), medicalService, department, doctor, MORNING,
                request);
        addScheduleRangeForDates(doctorSchedules, request.afternoonDates(), medicalService, department, doctor,
                AFTERNOON, request);
        addScheduleRangeForDates(doctorSchedules, request.eveningDates(), medicalService, department, doctor, EVENING,
                request);
        addScheduleRangeForDates(doctorSchedules, request.nightDates(), medicalService, department, doctor, NIGHT,
                request);

        return doctorScheduleRepository.saveAll(doctorSchedules);
    }

    private void addScheduleRangeForDates(
            List<DoctorSchedule> target,
            List<LocalDate> dates,
            MedicalService medicalService,
            Department department,
            Doctor doctor,
            ScheduleSession session,
            CreateDoctorScheduleRequest request
    ) {
        if (dates == null) {
            return;
        }
        for (LocalDate date : dates) {
            target.addAll(createDoctorScheduleRange(medicalService, department, doctor, date, session, request));
        }
    }

    @Override
    public DoctorSchedule getDoctorScheduleByIdForBooking(UUID doctorScheduleId) {
        DoctorSchedule doctorSchedule = doctorScheduleRepository.findById(doctorScheduleId)
                .orElseThrow(() -> new BadRequestException("Doctor schedule not found"));

        if (doctorSchedule.isDeleted()) {
            throw new BadRequestException("Doctor schedule not found");
        }
        if (doctorSchedule.getDate().isBefore(LocalDate.now(ZONE))) {
            throw new BadRequestException("Doctor schedule is not available");
        }
        return doctorSchedule;
    }

    @Override
    public DoctorSchedule getDoctorScheduleByTimeSlotId(String timeSlotId) {
        TimeSlot timeSlot = timeSlotServices.findTimeSlotByTimeSlotId(timeSlotId);
        DoctorSchedule doctorSchedule = timeSlot.getDoctorSchedule();

        if (timeSlot.isDeleted() || doctorSchedule.isDeleted()) {
            throw new BadRequestException("Time slot not found");
        }
        if (doctorSchedule.getDate().isBefore(LocalDate.now(ZONE))) {
            throw new BadRequestException("Doctor schedule is not available");
        }
        return doctorSchedule;
    }

    @Override
    public List<DoctorScheduleRoomResponse> getDoctorSchedulesByRoomAndDateAdmin(int roomId,
                                                                                 LocalDate date) {
        LocalDate targetDate = date != null ? date : LocalDate.now(ZONE);
        Room room = roomServices.findRoomById(roomId);

        return doctorScheduleRepository.findByRoomAndDateOrderByScheduleSession(room, targetDate).stream()
                .filter(s -> !s.isDeleted())
                .sorted(Comparator.comparing(DoctorSchedule::getScheduleSession))
                .map(schedule -> DoctorScheduleRoomResponse.from(schedule, calculateNumberOfBookings(schedule)))
                .collect(Collectors.toList());
    }

    @Override
    public List<DoctorScheduleRoomResponse> getDoctorSchedulesByDoctorAndDateAdmin(UUID staffId,
                                                                                   LocalDate date) {
        LocalDate targetDate = date != null ? date : LocalDate.now(ZONE);
        Doctor doctor = doctorServices.getDoctorById(staffId);

        return doctorScheduleRepository.findByDoctorAndDateOrderByScheduleSession(doctor, targetDate).stream()
                .filter(s -> !s.isDeleted())
                .sorted(Comparator.comparing(DoctorSchedule::getScheduleSession))
                .map(schedule -> DoctorScheduleRoomResponse.from(schedule, calculateNumberOfBookings(schedule)))
                .collect(Collectors.toList());
    }

    @Override
    public QueueBookingResponse increaseQueueNumber(UUID doctorScheduleId) {
        DoctorSchedule doctorSchedule = getDoctorScheduleById(doctorScheduleId);

        Long maxQueueNumber = bookingRepository.maxQueueNumberByDoctorSchedule(doctorSchedule);
        if (maxQueueNumber == null) {
            maxQueueNumber = 0L;
        }
        int newQueueNumber = Math.min(doctorSchedule.getQueueNumber() + 5, maxQueueNumber.intValue());
        doctorSchedule.setQueueNumber(newQueueNumber);
        doctorScheduleRepository.save(doctorSchedule);

        QueueBookingResponse response = getQueueBookingResponse(doctorSchedule);
        for (QueueBookingItem booking : response.queueBookingItems()) {
            notifyPatientAlmostUp(booking);
        }
        return response;
    }

    private void notifyPatientAlmostUp(QueueBookingItem booking) {
        if (booking.userId() == null) {
            return;
        }
        Account account = accountRepository.findAccountByUserIdAndDeletedIsFalse(booking.userId());
        if (account == null) {
            return;
        }

        String body = "Bệnh nhân " + booking.fullName() + " đã đến lượt khám. Vui lòng đến phòng "
                + booking.roomName() + " để khám bệnh";
        UUID notificationId = UUID.randomUUID();
        Map<String, String> data = Map.of(
                "title", "Đến lượt khám bệnh của bạn",
                "body", body,
                "action", "almostTimeForMedicalExam",
                "value", "",
                "notificationId", notificationId.toString(),
                "channelId", "booking"
        );

        Notification notification = new Notification();
        notification.setNotificationId(notificationId);
        notification.setTitle("Đến lượt khám bệnh của bạn");
        notification.setContent(body);
        notification.setData(serializeToJson(data));
        notification.setAccount(account);
        notification.setCreatedAt(Instant.now());
        notification.setLastModifiedAt(Instant.now());
        notification.setDeleted(false);
        notification.setState(NotificationState.NOT_RECEIVED);
        notificationRepository.save(notification);

        firebaseServices.sendNotificationToAccount(account, data);
    }

    private String serializeToJson(Map<String, String> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            log.error("Failed to serialize notification data", e);
            return "{}";
        }
    }

    @Override
    public QueueBookingResponse getQueueNumber(UUID doctorScheduleId) {
        return getQueueBookingResponse(getDoctorScheduleById(doctorScheduleId));
    }

    @Override
    public List<DoctorScheduleRoomResponse> getDoctorSchedulesByDepartmentId(Integer departmentId) {
        if (departmentId == null) {
            throw new BadRequestException("departmentId is required");
        }
        LocalDate today = LocalDate.now(ZONE);

        return doctorScheduleRepository
                .findByMedicalService_Department_DepartmentIdAndDateAndDeletedIsFalse(departmentId, today)
                .stream()
                .map(schedule -> DoctorScheduleRoomResponse.from(schedule, calculateNumberOfBookings(schedule)))
                .collect(Collectors.toList());
    }

    @Override
    public List<DoctorScheduleItemResponse> getTodayDoctorSchedules(String authorization) {
        Doctor doctor = doctorServices.getDoctorByToken(authorization);
        LocalDate today = LocalDate.now(ZONE);

        return doctorScheduleRepository
                .findByDoctorAndDateAndDeletedIsFalseOrderByScheduleSessionAsc(doctor, today)
                .stream()
                .sorted(Comparator.comparing(DoctorSchedule::getScheduleSession))
                .map(DoctorScheduleItemResponse::from)
                .toList();
    }

    @Override
    public PaginationResponse<MedicalExaminationRecordItemResponse> searchMedicalExaminationRecord(
            String authorization,
            UUID doctorScheduleId,
            String patientName,
            MedicalExamState state,
            int page,
            int size
    ) {
        DoctorSchedule doctorSchedule = doctorGetScheduleById(authorization, doctorScheduleId);
        Pageable pageable = PageRequest.of(page, size);
        Page<MedicalExaminationRecord> examinationRecords;

        if (state == MedicalExamState.WAITING) {
            // Schedules dated yesterday through today (BETWEEN is inclusive).
            LocalDate todayDate = LocalDate.now(DateCommon.ZONE);
            LocalDate yesterday = todayDate.minusDays(1);
            LocalDate today = todayDate;
            examinationRecords = examinationRepository.findWaitingAndAnotherScheduleExamRecord(
                    doctorSchedule, doctorSchedule.getMedicalService(), patientName,
                    MedicalExamState.WAITING, MedicalExamState.PROCESSING, yesterday, today, pageable
            );
        } else {
            examinationRecords = examinationRepository.findProcessingExamRecord(
                    doctorSchedule, patientName, MedicalExamState.PROCESSING, pageable
            );
        }

        List<MedicalExaminationRecordItemResponse> items = examinationRecords.stream()
                .map(MedicalExaminationRecordItemResponse::from)
                .toList();

        return PaginationResponse.<MedicalExaminationRecordItemResponse>builder()
                .items(items)
                .totalItems((int) examinationRecords.getTotalElements())
                .totalPages(examinationRecords.getTotalPages())
                .page(page)
                .limit(size)
                .build();
    }

    @Override
    public Map<String, String> countMedicalExaminationRecord(String authorization,
                                                             UUID doctorScheduleId) {
        DoctorSchedule doctorSchedule = doctorGetScheduleById(authorization, doctorScheduleId);

        long waiting = examinationRepository.countByDoctorScheduleAndStateAndDeletedIsFalse(doctorSchedule,
                MedicalExamState.WAITING);
        long processing = examinationRepository.countByDoctorScheduleAndStateAndDeletedIsFalse(doctorSchedule,
                MedicalExamState.PROCESSING);

        return Map.of(
                "waiting", String.valueOf(waiting),
                "processing", String.valueOf(processing)
        );
    }

    @Override
    public DoctorScheduleListsResponse getDoctorTimeTable(String authorization) {
        Doctor doctor = doctorServices.getDoctorByToken(authorization);

        LocalDate startDate = LocalDate.now(ZONE).withDayOfMonth(1);
        LocalDate endDate = startDate.plusMonths(2);

        List<DoctorScheduleItemResponse> schedule = doctorScheduleRepository
                .findByDoctorAndDateBetweenAndDeletedIsFalseOrderByDateAscScheduleSessionAsc(doctor, startDate, endDate)
                .stream()
                .sorted(TIME_TABLE_ORDER)
                .map(DoctorScheduleItemResponse::from)
                .toList();

        List<DoctorScheduleItemResponse> examinationSchedule = doctorScheduleRepository
                .findByDoctorAndDateBetweenAndDeletedIsFalseAndScheduleTypeOrderByDateAscScheduleSessionAsc(
                        doctor, startDate, endDate, ScheduleType.EXAMINATION)
                .stream()
                .sorted(TIME_TABLE_ORDER)
                .map(DoctorScheduleItemResponse::from)
                .toList();

        List<DoctorScheduleItemResponse> inpatientExaminationSchedule = doctorScheduleRepository
                .findByDoctorAndDateBetweenAndDeletedIsFalseAndScheduleTypeOrderByDateAscScheduleSessionAsc(
                        doctor, startDate, endDate, ScheduleType.INPATIENT_EXAMINATION)
                .stream()
                .sorted(TIME_TABLE_ORDER)
                .map(DoctorScheduleItemResponse::from)
                .toList();

        return new DoctorScheduleListsResponse(schedule, examinationSchedule, inpatientExaminationSchedule);
    }

    @Override
    public DoctorSchedule getDoctorScheduleById(UUID doctorScheduleId) {
        DoctorSchedule doctorSchedule = doctorScheduleRepository.findById(doctorScheduleId)
                .orElseThrow(() -> new BadRequestException("Doctor schedule not found"));

        if (doctorSchedule.isDeleted()) {
            throw new BadRequestException("Doctor schedule not found");
        }
        if (doctorSchedule.getDate().isBefore(LocalDate.now(ZONE))) {
            throw new BadRequestException("Doctor schedule is not available");
        }
        return doctorSchedule;
    }

    @Override
    public DoctorSchedule getDoctorScheduleByIdForAccept(UUID doctorScheduleId) {
        DoctorSchedule doctorSchedule = doctorScheduleRepository.findById(doctorScheduleId)
                .orElseThrow(() -> new BadRequestException("Doctor schedule not found"));

        if (doctorSchedule.isDeleted()) {
            throw new BadRequestException("Doctor schedule not found");
        }
        return doctorSchedule;
    }

    private QueueBookingResponse getQueueBookingResponse(DoctorSchedule doctorSchedule) {
        int limit = doctorSchedule.getQueueNumber() % 5 != 0 ? doctorSchedule.getQueueNumber() % 5 : 5;

        Pageable pageable = PageRequest.of(0, limit);
        Page<Booking> bookings = bookingRepository
                .findBookingsByTimeSlot_DoctorScheduleAndQueueNumberLessThanEqualAndDeletedIsFalseOrderByQueueNumberDesc(
                        doctorSchedule, doctorSchedule.getQueueNumber(), pageable);

        Long maxQueueNumber = bookingRepository.maxQueueNumberByDoctorSchedule(doctorSchedule);
        if (maxQueueNumber == null) {
            maxQueueNumber = 0L;
        }
        long leftQueueNumber = bookingRepository
                .countByTimeSlot_DoctorScheduleAndDeletedIsFalseAndQueueNumberGreaterThan(doctorSchedule,
                        doctorSchedule.getQueueNumber());

        return QueueBookingResponse.from(doctorSchedule, maxQueueNumber, leftQueueNumber,
                bookings.getContent().stream().sorted(Comparator.comparingInt(Booking::getQueueNumber)).toList());
    }

    public long calculateNumberOfBookings(DoctorSchedule schedule) {
        return bookingRepository.countByTimeSlot_DoctorScheduleAndDeletedIsFalseAndQueueNumberGreaterThan(schedule, -1);
    }

    private List<DoctorSchedule> createDoctorScheduleRange(
            MedicalService medicalService,
            Department department,
            Doctor doctor,
            LocalDate date,
            ScheduleSession scheduleSession,
            CreateDoctorScheduleRequest request
    ) {
        Room room = roomServices.findRoomById(request.roomId());
        if (room.getDepartment().getDepartmentId() != department.getDepartmentId()) {
            throw new BadRequestException("Room is not in your department");
        }

        doctorScheduleRepository.findByRoomAndDateAndScheduleSessionAndDeletedIsFalse(room, date, scheduleSession)
                .ifPresent(existing -> {
                    throw new BadRequestException("Room is not available");
                });

        Optional<DoctorSchedule> doctorConflict = doctorScheduleRepository
                .findByDoctorAndDateAndScheduleSessionAndDeletedIsFalse(doctor, date, scheduleSession);
        if (doctorConflict.isPresent() && request.scheduleType() == ScheduleType.EXAMINATION) {
            throw new BadRequestException("Doctor is not available");
        }

        DoctorSchedule doctorSchedule = new DoctorSchedule();
        doctorSchedule.setDoctorScheduleId(UUID.randomUUID());
        doctorSchedule.setDoctor(doctor);
        doctorSchedule.setRoom(room);
        doctorSchedule.setMedicalService(medicalService);
        doctorSchedule.setSlot(request.slotPerTimeSlot() * 4);
        // NOTE: DayOfWeek.getValue() is Mon=1..Sun=7, unlike the old Calendar convention (Sun=1..Sat=7).
        // Confirm nothing downstream reads dayOfWeek expecting the old Calendar convention.
        doctorSchedule.setDayOfWeek(date.getDayOfWeek().getValue());
        doctorSchedule.setDate(date);
        doctorSchedule.setScheduleSession(scheduleSession);
        doctorSchedule.setScheduleType(request.scheduleType());
        doctorSchedule.setDeleted(false);

        int startTimeSlotId = scheduleSession == MORNING ? 0 : 4;
        List<TimeSlot> timeSlots = new ArrayList<>();
        for (int i = startTimeSlotId; i < startTimeSlotId + 4; i++) {
            timeSlots.add(
                    new TimeSlot(doctorSchedule, request.slotPerTimeSlot(), (i % 4) * request.slotPerTimeSlot() + 1,
                            i));
        }
        doctorSchedule.setTimeSlots(timeSlots);

        return List.of(doctorSchedule);
    }

    /**
     * Loads the doctor for this token and verifies they head their own department,
     * via the department -> headDoctor association (not a flag on Doctor).
     */
    private Doctor getHeadDoctor(String authorization) {
        Doctor doctor = doctorServices.getDoctorByToken(authorization);
        Department department = doctor.getDepartment();

        boolean isHead = department != null
                && department.getHeadDoctor() != null
                && department.getHeadDoctor().getStaffId().equals(doctor.getStaffId());

        if (!isHead) {
            throw new NotFoundException("You are not head of department");
        }
        return doctor;
    }

    @Override
    public ScheduleRoomHeadDoctorResponse getScheduleHeadDoctor(String authorization,
                                                                int roomId,
                                                                LocalDate date) {
        Doctor headDoctor = getHeadDoctor(authorization);
        Department department = headDoctor.getDepartment();

        Room room = roomServices.findRoomById(roomId);
        if (room.getDepartment().getDepartmentId() != department.getDepartmentId()) {
            throw new BadRequestException("Room is not in your department");
        }

        LocalDate targetDate = date != null ? date : LocalDate.now(ZONE);

        return new ScheduleRoomHeadDoctorResponse(
                getScheduleItemResponseByRoomAndSessionAndDate(room, MORNING, targetDate),
                getScheduleItemResponseByRoomAndSessionAndDate(room, AFTERNOON, targetDate),
                getScheduleItemResponseByRoomAndSessionAndDate(room, EVENING, targetDate),
                getScheduleItemResponseByRoomAndSessionAndDate(room, NIGHT, targetDate)
        );
    }

    private ScheduleRoomItemResponse getScheduleItemResponseByRoomAndSessionAndDate(
            Room room,
            ScheduleSession scheduleSession,
            LocalDate date
    ) {
        DoctorSchedule schedule = doctorScheduleRepository
                .findByRoomAndScheduleSessionAndDateAndDeletedIsFalse(room, scheduleSession, date);

        return ScheduleRoomItemResponse.from(schedule, schedule == null ? 0 : calculateNumberOfBookings(schedule));
    }

    @Override
    public InvalidDateResponse getInvalidExaminationDateSchedule(String authorization,
                                                                 int roomId,
                                                                 UUID doctorId) {
        Doctor headDoctor = getHeadDoctor(authorization);
        Department department = headDoctor.getDepartment();

        Doctor doctor = doctorServices.getDoctorById(doctorId);
        if (doctor.getDepartment().getDepartmentId() != department.getDepartmentId()) {
            throw new BadRequestException("Doctor is not in your department");
        }

        Room room = roomServices.findRoomById(roomId);
        if (room.getDepartment().getDepartmentId() != department.getDepartmentId()) {
            throw new BadRequestException("Room is not in your department");
        }

        return InvalidDateResponse.builder()
                .mornings(getInvalidExaminationDate(room, doctor, MORNING))
                .afternoons(getInvalidExaminationDate(room, doctor, AFTERNOON))
                .evenings(null)
                .nights(null)
                .build();
    }

    @Override
    public InvalidDateResponse getInvalidTreatmentDateSchedule(String authorization,
                                                               int roomId,
                                                               UUID doctorId) {
        Doctor headDoctor = getHeadDoctor(authorization);
        Department department = headDoctor.getDepartment();

        Doctor doctor = doctorServices.getDoctorById(doctorId);
        if (doctor.getDepartment().getDepartmentId() != department.getDepartmentId()) {
            throw new BadRequestException("Doctor is not in your department");
        }

        Room room = roomServices.findRoomById(roomId);
        if (room.getDepartment().getDepartmentId() != department.getDepartmentId()) {
            throw new BadRequestException("Room is not in your department");
        }

        return InvalidDateResponse.builder()
                .mornings(getInvalidTreatmentDate(room, doctor, MORNING))
                .afternoons(getInvalidTreatmentDate(room, doctor, AFTERNOON))
                .evenings(getInvalidTreatmentDate(room, doctor, EVENING))
                .nights(getInvalidTreatmentDate(room, doctor, NIGHT))
                .build();
    }

    @Override
    public boolean deleteDoctorSchedule(String authorization,
                                        UUID doctorScheduleId) {
        Department department = getHeadDoctor(authorization).getDepartment();

        DoctorSchedule doctorSchedule = doctorScheduleRepository.findById(doctorScheduleId)
                .orElseThrow(() -> new NotFoundException("Doctor schedule not found"));
        checkScheduleInDepartment(doctorSchedule, department);

        if (calculateNumberOfBookings(doctorSchedule) > 0) {
            throw new BadRequestException("Cant delete schedule has booking");
        }

        doctorSchedule.setDeleted(true);
        doctorScheduleRepository.save(doctorSchedule);
        return true;
    }

    @Override
    public List<LocalDate> getDateHasSchedule(String authorization,
                                              int roomId) {
        Doctor headDoctor = getHeadDoctor(authorization);
        Department department = headDoctor.getDepartment();

        Room room = roomServices.findRoomById(roomId);
        if (room.getDepartment().getDepartmentId() != department.getDepartmentId()) {
            throw new BadRequestException("Room is not in your department");
        }

        return getMergedScheduleRoom(room).stream().map(DoctorSchedule::getDate).collect(Collectors.toList());
    }

    private List<DoctorSchedule> getMergedScheduleRoom(Room room) {
        List<DoctorSchedule> morningSchedules = doctorScheduleRepository.findByRoomAndScheduleSessionAndDeletedIsFalse(
                room, MORNING);
        List<DoctorSchedule> afternoonSchedules = doctorScheduleRepository.findByRoomAndScheduleSessionAndDeletedIsFalse(
                room, AFTERNOON);
        return Stream.concat(morningSchedules.stream(), afternoonSchedules.stream()).distinct().toList();
    }

    @Override
    public List<LocalDate> getDateHasDoctorSchedule(UUID staffId) {
        Doctor doctor = doctorServices.getDoctorById(staffId);
        List<DoctorSchedule> morningSchedules = doctorScheduleRepository.findByDoctorAndScheduleSessionAndDeletedIsFalse(
                doctor, MORNING);
        List<DoctorSchedule> afternoonSchedules = doctorScheduleRepository.findByDoctorAndScheduleSessionAndDeletedIsFalse(
                doctor, AFTERNOON);

        return Stream.concat(morningSchedules.stream(), afternoonSchedules.stream())
                .distinct()
                .map(DoctorSchedule::getDate)
                .collect(Collectors.toList());
    }

    @Override
    public List<LocalDate> getDateHasDoctorScheduleRoom(int roomId) {
        Room room = roomServices.findRoomById(roomId);
        return getMergedScheduleRoom(room).stream().map(DoctorSchedule::getDate).collect(Collectors.toList());
    }

    private List<LocalDate> getInvalidExaminationDate(Room room,
                                                      Doctor doctor,
                                                      ScheduleSession scheduleSession) {
        List<DoctorSchedule> byDoctor = doctorScheduleRepository.findByDoctorAndScheduleSessionAndDeletedIsFalse(doctor,
                scheduleSession);
        List<DoctorSchedule> byRoom = doctorScheduleRepository.findByRoomAndScheduleSessionAndDeletedIsFalse(room,
                scheduleSession);

        return Stream.concat(byDoctor.stream(), byRoom.stream())
                .distinct()
                .map(DoctorSchedule::getDate)
                .collect(Collectors.toList());
    }

    private List<LocalDate> getInvalidTreatmentDate(Room room,
                                                    Doctor doctor,
                                                    ScheduleSession scheduleSession) {
        List<DoctorSchedule> byDoctor = doctorScheduleRepository
                .findByDoctorAndScheduleSessionAndScheduleTypeAndDeletedIsFalse(doctor, scheduleSession,
                        ScheduleType.EXAMINATION);
        List<DoctorSchedule> byRoom = doctorScheduleRepository
                .findByRoomAndScheduleSessionAndScheduleTypeAndDeletedIsFalse(room, scheduleSession,
                        ScheduleType.INPATIENT_EXAMINATION);

        return Stream.concat(byDoctor.stream(), byRoom.stream())
                .distinct()
                .map(DoctorSchedule::getDate)
                .collect(Collectors.toList());
    }

    private DoctorSchedule doctorGetScheduleById(String authorization,
                                                 UUID doctorScheduleId) {
        Doctor doctor = doctorServices.getDoctorByToken(authorization);
        DoctorSchedule doctorSchedule = doctorScheduleRepository.findById(doctorScheduleId)
                .orElseThrow(() -> new BadRequestException("Doctor schedule not found"));

        if (doctorSchedule.isDeleted()) {
            throw new BadRequestException("Doctor schedule not found");
        }
        if (!doctorSchedule.getDoctor().getStaffId().equals(doctor.getStaffId())) {
            throw new BadRequestException("Doctor schedule is not yours");
        }
        return doctorSchedule;
    }

    @Override
    public List<ActiveDoctorResponse> getActiveDoctorsInDepartment(String authorization) {
        Doctor headDoctor = getHeadDoctor(authorization);
        return doctorRepository.findByDepartmentAndDeletedIsFalse(headDoctor.getDepartment()).stream()
                .map(ActiveDoctorResponse::from)
                .toList();
    }

    @Override
    public List<ActiveDoctorResponse> getDoctorsInDepartmentHasNoScheduleOnDate(
            String authorization,
            UUID scheduleId,
            UUID staffId,
            boolean isExamination
    ) {
        Doctor headDoctor = getHeadDoctor(authorization);
        Department department = headDoctor.getDepartment();

        DoctorSchedule doctorSchedule = doctorScheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new BadRequestException("Doctor schedule not found"));

        List<Doctor> activeDoctors;
        if (isExamination) {
            activeDoctors = new ArrayList<>(doctorRepository.findActiveDoctorsForExamination(
                    department, doctorSchedule.getDate(), doctorSchedule.getScheduleSession()));
            activeDoctors.add(doctorServices.getDoctorById(staffId));
        } else {
            activeDoctors = doctorRepository.findActiveDoctorsForNonExamination(
                    department, doctorSchedule.getDate(), ScheduleType.EXAMINATION,
                    doctorSchedule.getScheduleSession());
        }

        return activeDoctors.stream()
                .map(ActiveDoctorResponse::from)
                .toList();
    }

    @Override
    public DoctorSchedule updateDoctorSchedule(String authorization,
                                               UUID doctorScheduleId,
                                               UpdateDoctorScheduleRequest request) {
        Doctor headDoctor = getHeadDoctor(authorization);
        Department department = headDoctor.getDepartment();

        Doctor doctor = doctorServices.getDoctorById(request.doctorId());
        if (doctor.getDepartment().getDepartmentId() != department.getDepartmentId()) {
            throw new BadRequestException("Doctor is not in your department");
        }

        DoctorSchedule doctorSchedule = doctorScheduleRepository.findById(doctorScheduleId)
                .orElseThrow(() -> new NotFoundException("Doctor schedule not found"));
        checkScheduleInDepartment(doctorSchedule, department);

        // Check the stored date: the date in the request is not what gets changed
        if (!doctorSchedule.getDate().isAfter(LocalDate.now(ZONE))) {
            throw new BadRequestException("Not today or the previous days");
        }

        Integer slotPerHour = request.slotPerHour();
        if (doctorSchedule.getScheduleType() == ScheduleType.EXAMINATION) {
            if (slotPerHour == null || slotPerHour == 0 || slotPerHour * 4 < doctorSchedule.getSlot()) {
                throw new BadRequestException("Invalid Slot Per Hour");
            }
        }

        doctorSchedule.setDoctor(doctor);
        if (doctorSchedule.getScheduleType() == ScheduleType.EXAMINATION) {
            doctorSchedule.setSlot(slotPerHour * 4);
            for (TimeSlot timeSlot : doctorSchedule.getTimeSlots()) {
                timeSlot.setMaxSlot(slotPerHour);
            }
        }

        return doctorScheduleRepository.save(doctorSchedule);
    }

    private void checkScheduleInDepartment(DoctorSchedule doctorSchedule, Department department) {
        Room room = doctorSchedule.getRoom();
        if (room == null || room.getDepartment() == null
                || room.getDepartment().getDepartmentId() != department.getDepartmentId()) {
            throw new BadRequestException("Schedule is not in your department");
        }
    }
}