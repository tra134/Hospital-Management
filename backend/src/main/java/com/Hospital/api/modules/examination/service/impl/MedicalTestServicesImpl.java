package com.Hospital.api.modules.examination.service.impl;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.common.exception.AccessDeniedException;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.integration.cloudinary.ICloudinaryServices;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.examination.constant.MedicalTestState;
import com.Hospital.api.modules.examination.dto.request.CompleteMedicalTestRequest;
import com.Hospital.api.modules.examination.dto.request.CreateMedicalTestRequest;
import com.Hospital.api.modules.examination.dto.response.MedicalTestRecordResponse;
import com.Hospital.api.modules.examination.dto.response.MedicalTestResultResponse;
import com.Hospital.api.modules.examination.dto.response.PatientMedicalTestDetailsResponse;
import com.Hospital.api.modules.examination.dto.response.SearchMedicalTestResponse;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.examination.repository.MedicalTestRepository;
import com.Hospital.api.modules.examination.service.IMedicalTestServices;
import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.constant.ServiceType;
import com.Hospital.api.modules.organization.dto.response.LabRoomResponse;
import com.Hospital.api.modules.organization.dto.response.MedicalServiceResponse;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.organization.repository.RoomRepository;
import com.Hospital.api.modules.organization.service.IMedicalServiceServices;
import com.Hospital.api.modules.organization.service.IRoomServices;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.patient.service.IPatientServices;
import com.Hospital.api.modules.payment.constant.PaymentMethod;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.dto.request.PayMedicalTestRequest;
import com.Hospital.api.modules.payment.dto.response.PaymentResponse;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.service.IPaymentServices;
import com.Hospital.api.modules.staff.entity.LaboratoryTechnician;
import com.Hospital.api.modules.staff.service.ILaboratoryTechnicianServices;
import com.Hospital.api.modules.notification.constant.StaffNotificationRole;
import com.Hospital.api.modules.notification.constant.StaffNotificationType;
import com.Hospital.api.modules.notification.event.StaffNotificationEvent;
import com.Hospital.api.modules.staff.entity.Doctor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
public class MedicalTestServicesImpl implements IMedicalTestServices {
    // How many patients a laboratory room calls up each time "next" is pressed.
    private static final int QUEUE_STEP = 5;

    private final IMedicalServiceServices medicalServiceServices;
    private final MedicalTestRepository medicalTestRepository;
    private final ILaboratoryTechnicianServices laboratoryTechnicianServices;
    private final ICloudinaryServices cloudinaryServices;
    private final IPaymentServices paymentServices;
    private final IPatientServices patientServices;
    private final IRoomServices roomServices;
    private final RoomRepository roomRepository;
    private final IAccountServices accountServices;
    private final ApplicationEventPublisher eventPublisher;

    public MedicalTestServicesImpl(
            IMedicalServiceServices medicalServiceServices,
            MedicalTestRepository medicalTestRepository,
            ILaboratoryTechnicianServices laboratoryTechnicianServices,
            ICloudinaryServices cloudinaryServices,
            IPaymentServices paymentServices,
            IPatientServices patientServices,
            IRoomServices roomServices,
            RoomRepository roomRepository,
            IAccountServices accountServices,
            ApplicationEventPublisher eventPublisher
    ) {
        this.medicalServiceServices = medicalServiceServices;
        this.medicalTestRepository = medicalTestRepository;
        this.laboratoryTechnicianServices = laboratoryTechnicianServices;
        this.cloudinaryServices = cloudinaryServices;
        this.paymentServices = paymentServices;
        this.patientServices = patientServices;
        this.roomServices = roomServices;
        this.roomRepository = roomRepository;
        this.accountServices = accountServices;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public MedicalTest acceptMedicalTest(String authorization, UUID medicalTestId) {
        if (medicalTestId == null) {
            throw new BadRequestException("Invalid medical test id", 400);
        }

        LaboratoryTechnician technician = laboratoryTechnicianServices.getLaboratoryTechnicianByToken(authorization);
        MedicalTest medicalTest = getMedicalTestById(medicalTestId);
        if (medicalTest.getState() != MedicalTestState.WAITING) {
            throw new BadRequestException("Invalid medical test state", 400);
        }
        // Outpatient tests are paid first; inpatient tests are billed at discharge.
        HospitalAdmission admission = medicalTest.getHospitalAdmission();
        boolean openAdmission = admission != null
                && admission.getState() != HospitalAdmissionState.DISCHARGED
                && !Boolean.TRUE.equals(admission.getPaidDischargeFee());
        if (!isPaid(medicalTest) && !openAdmission) {
            throw new BadRequestException("Medical test is not paid", 400);
        }

        medicalTest.setLaboratoryTechnician(technician);
        return updateStateMedicalTest(medicalTest, MedicalTestState.PROCESSING);
    }

    @Override
    public MedicalTestRecordResponse getMedicalTestRecordById(UUID medicalTestId) {
        MedicalTest medicalTest = getMedicalTestById(medicalTestId);
        MedicalExaminationRecord examinationRecord = medicalTest.getMedicalExaminationRecord();
        if (examinationRecord == null) {
            examinationRecord = medicalTest.getHospitalAdmission().getMedicalExaminationRecord();
        }
        return MedicalTestRecordResponse.from(examinationRecord, medicalTest);
    }

    @Override
    public boolean completeMedicalTest(String authorization, UUID medicalTestId, CompleteMedicalTestRequest request)
            throws IOException {
        LaboratoryTechnician technician = laboratoryTechnicianServices.getLaboratoryTechnicianByToken(authorization);
        MedicalTest medicalTest = getMedicalTestById(medicalTestId);
        if (medicalTest.getState() != MedicalTestState.PROCESSING) {
            throw new BadRequestException("Invalid medical test state", 400);
        }
        if (medicalTest.getLaboratoryTechnician() != null
                && !medicalTest.getLaboratoryTechnician().getStaffId().equals(technician.getStaffId())) {
            throw new BadRequestException("Medical test is handled by another technician", 403);
        }
        // Uploaded in the request thread: a multipart file is gone once the request ends.
        String url = cloudinaryServices.uploadFile(request.file());

        medicalTest.setResultFileUrl(url);
        medicalTest.setTestResult(request.testResult());
        medicalTestRepository.save(medicalTest);
        updateStateMedicalTest(medicalTest, MedicalTestState.DONE);
        notifyOrderingDoctor(medicalTest);
        return true;
    }

    @Override
    public PatientMedicalTestDetailsResponse patientGetMedicalTestDetails(String authorization, String medicalTestCode) {
        Account account = accountServices.findAccountByToken(authorization);
        MedicalTest medicalTest = medicalTestRepository.findByMedicalTestCodeAndDeletedIsFalse(medicalTestCode)
                .orElseThrow(() -> new NotFoundException("Not found medical test", 10010));

        // Only the owner of the profile or a staff member may see the test
        Account owner = patientProfileOf(medicalTest).getAccount();
        boolean isOwner = owner != null && owner.getUserId().equals(account.getUserId());
        if (!isOwner && account.getStaff() == null) {
            throw new AccessDeniedException("Medical test does not belong to this account");
        }

        if (isPaid(medicalTest)) {
            throw new BadRequestException("This medical test has been paid", 10011);
        }
        return PatientMedicalTestDetailsResponse.from(patientProfileOf(medicalTest), medicalTest);
    }

    @Override
    @Transactional
    public PaymentResponse patientPayMedicalTest(String authorization, PayMedicalTestRequest request, String origin) {
        // Cash is taken only at the cashier counter.
        if (request.paymentMethod() == PaymentMethod.CASH) {
            throw new BadRequestException("Payment method not supported", 10013);
        }
        Account account = accountServices.findAccountByToken(authorization);
        MedicalTest medicalTest = medicalTestRepository.findByMedicalTestCodeAndDeletedIsFalse(request.referenceCode())
                .orElseThrow(() -> new NotFoundException("Not found medical test", 10010));
        Account owner = patientProfileOf(medicalTest).getAccount();
        if (owner == null || !owner.getUserId().equals(account.getUserId())) {
            throw new BadRequestException("Medical test does not belong to this account", 403);
        }
        Transaction transaction = paymentServices.createMedicalTestTransaction(request, origin, null);
        return paymentServices.createMedicalTestPaymentUrl(transaction, request);
    }

    @Override
    public List<MedicalServiceResponse> patientGetMedicalTests(int page, int limit) {
        return medicalServiceServices.doctorGetAllMedicalTests(page, limit);
    }

    @Override
    public List<MedicalTestResultResponse> patientGetMedicalTestResults(
            String authorization,
            String patientCode,
            LocalDate fromDate,
            LocalDate toDate,
            String sort,
            int serviceId
    ) {
        Account account = accountServices.findAccountByToken(authorization);
        Patient patient = patientServices.findPatientByPatientCode(patientCode);
        boolean owned = patient.getPatientProfiles().stream()
                .anyMatch(profile -> !profile.isDeleted() && profile.getAccount() != null
                        && profile.getAccount().getUserId().equals(account.getUserId()));
        if (!owned) {
            throw new BadRequestException("Medical test results not belong to this account");
        }

        Sort order = Sort.by("ASC".equals(sort) ? Sort.Direction.ASC : Sort.Direction.DESC, "date");
        return medicalTestRepository.findResultsByPatient(patient, fromDate, toDate, serviceId, order).stream()
                .map(MedicalTestResultResponse::from)
                .toList();
    }

    @Override
    public List<LabRoomResponse> getLabRooms(RoomType roomType) {
        if (roomType != RoomType.LABORATORY_ROOM_NORMAL && roomType != RoomType.LABORATORY_ROOM_ADMISSION) {
            throw new BadRequestException("Invalid room type", 400);
        }
        return roomServices.getRoomsByType(List.of(roomType)).stream()
                .map(room -> LabRoomResponse.from(
                        room, room.getMedicalTestQueueNumber(), room.getMedicalTestQueueNumberMax()))
                .toList();
    }

    @Override
    public PaginationResponse<SearchMedicalTestResponse> getMedicalTestsByRoomId(
            Integer roomId,
            String search,
            MedicalTestState state,
            int page,
            int size
    ) {
        Room room = getLabRoomById(roomId);
        Pageable pageable = PageRequest.of(page, size);
        Page<MedicalTest> medicalTests = room.getRoomType() == RoomType.LABORATORY_ROOM_NORMAL
                ? medicalTestRepository.findByRoomAndStateAndDeletedIsFalseOrderByQueueNumber(
                room, search, state, pageable)
                : medicalTestRepository.findAdmissionTestByRoomAndStateAndDeletedIsFalseOrderByQueueNumber(
                room, search, state, pageable);

        return PaginationResponse.<SearchMedicalTestResponse>builder()
                .items(medicalTests.getContent().stream().map(SearchMedicalTestResponse::from).toList())
                .totalItems((int) medicalTests.getTotalElements())
                .totalPages(medicalTests.getTotalPages())
                .page(page)
                .limit(size)
                .build();
    }

    @Override
    @Transactional
    public Map<String, String> getNextQueueNumber(Integer roomId) {
        Room room = getLabRoomById(roomId, true);
        if (room.getMedicalTestQueueNumber() >= room.getMedicalTestQueueNumberMax()) {
            throw new BadRequestException("No more patient", 10050);
        }

        int nextNumber = Math.min(room.getMedicalTestQueueNumber() + QUEUE_STEP, room.getMedicalTestQueueNumberMax());
        room.setMedicalTestQueueNumber(nextNumber);
        roomServices.saveRoom(room);

        return Map.of("current", String.valueOf(nextNumber),
                "total", String.valueOf(room.getMedicalTestQueueNumberMax()));
    }

    @Override
    public Map<String, String> getRoomCounter(Integer roomId) {
        Room room = getLabRoomById(roomId);
        long processing = medicalTestRepository.countByRoomAndStateAndDeletedIsFalse(room, MedicalTestState.PROCESSING);
        long waiting = medicalTestRepository.countByRoomAndStateAndDeletedIsFalse(room, MedicalTestState.WAITING);

        return Map.of("processing", String.valueOf(processing), "waiting", String.valueOf(waiting));
    }

    @Override
    @Transactional
    public MedicalTest createMedicalTest(
            CreateMedicalTestRequest request,
            MedicalExaminationRecord examinationRecord,
            HospitalAdmission hospitalAdmission
    ) {
        MedicalServiceResponse service = medicalServiceServices
                .getMedicalServiceByIdAndServiceType(request.serviceId(), ServiceType.MedicalTest);
        MedicalService medicalService = medicalServiceServices.findMedicalServiceById(request.serviceId());

        MedicalTest medicalTest = new MedicalTest();
        medicalTest.setMedicalService(medicalService);
        medicalTest.setMedicalExaminationRecord(examinationRecord);
        medicalTest.setHospitalAdmission(hospitalAdmission);
        medicalTest.setNote(request.note());
        medicalTest.setPrice(BigDecimal.valueOf(medicalService.getPrice()));

        // Pick the laboratory room with the shortest queue, then take the next queue number there.
        Page<Room> roomPage = roomRepository.findLaboratoryRoom(
                medicalService,
                hospitalAdmission != null ? RoomType.LABORATORY_ROOM_ADMISSION : RoomType.LABORATORY_ROOM_NORMAL,
                PageRequest.of(0, 1)
        );
        if (roomPage.getContent().isEmpty()) {
            throw new NotFoundException("Laboratory Room not found");
        }
        // Re-read the chosen room under a row lock, so two tests never take the same number.
        Room laboratoryRoom = roomRepository.findByIdForUpdate(roomPage.getContent().get(0).getRoomId())
                .orElseThrow(() -> new NotFoundException("Laboratory Room not found"));
        int queueNumber = laboratoryRoom.getMedicalTestQueueNumberMax() + 1;
        medicalTest.setQueueNumber(queueNumber);
        medicalTest.setRoom(laboratoryRoom);
        laboratoryRoom.setMedicalTestQueueNumberMax(queueNumber);
        medicalTest.setDate(LocalDate.now(com.Hospital.api.common.util.DateCommon.ZONE));

        roomRepository.save(laboratoryRoom);
        MedicalTest saved = medicalTestRepository.save(medicalTest);
        notifyTestOrdered(saved, medicalService, examinationRecord, hospitalAdmission);
        return saved;
    }

    // The lab sees the new order; for an outpatient, who pays before the test, the cashier does too.
    private void notifyTestOrdered(MedicalTest test, MedicalService service, MedicalExaminationRecord record,
                                   HospitalAdmission admission) {
        try {
            publishTestOrdered(test, service, record, admission);
        } catch (RuntimeException e) {
            log.warn("Could not notify about medical test {}", test.getMedicalTestId(), e);
        }
    }

    private void publishTestOrdered(MedicalTest test, MedicalService service, MedicalExaminationRecord record,
                                    HospitalAdmission admission) {
        PatientProfile profile = record != null ? record.getPatientProfile()
                : admission != null ? admission.getPatientProfile() : null;
        String content = service.getServiceName() + " - " + (profile == null ? "Bệnh nhân" : profile.getFullName())
                + " (số " + test.getQueueNumber() + ")";
        eventPublisher.publishEvent(StaffNotificationEvent.toRole(StaffNotificationRole.LABORATORY_TECHNICIAN, null,
                StaffNotificationType.MEDICAL_TEST_ORDERED, "Có chỉ định xét nghiệm mới", content, "MEDICAL_TEST",
                test.getMedicalTestId()));
        if (record != null) {
            eventPublisher.publishEvent(StaffNotificationEvent.toRole(StaffNotificationRole.CASHIER, null,
                    StaffNotificationType.PAYMENT_REQUIRED, "Cần thu tiền xét nghiệm", content, "MEDICAL_TEST",
                    test.getMedicalTestId()));
        }
    }

    // The result goes back to the doctor who ordered the test.
    private void notifyOrderingDoctor(MedicalTest test) {
        try {
            publishResultReady(test);
        } catch (RuntimeException e) {
            log.warn("Could not notify the doctor about medical test {}", test.getMedicalTestId(), e);
        }
    }

    private void publishResultReady(MedicalTest test) {
        Doctor doctor = null;
        MedicalExaminationRecord record = test.getMedicalExaminationRecord();
        if (record != null && record.getDoctorSchedule() != null) {
            doctor = record.getDoctorSchedule().getDoctor();
        } else if (test.getHospitalAdmission() != null) {
            doctor = test.getHospitalAdmission().getDoctor();
        }
        if (doctor == null) {
            return;
        }
        PatientProfile profile = patientProfileOf(test);
        String content = test.getMedicalService().getServiceName() + " - "
                + (profile == null ? "Bệnh nhân" : profile.getFullName());
        eventPublisher.publishEvent(StaffNotificationEvent.toStaff(doctor.getStaffId(),
                StaffNotificationType.MEDICAL_TEST_RESULT_READY, "Có kết quả xét nghiệm", content, "MEDICAL_TEST",
                test.getMedicalTestId()));
    }

    @Override
    public Page<MedicalTest> getMedicalTestsByHospitalAdmission(
            HospitalAdmission hospitalAdmission,
            int serviceId,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        if (serviceId > 0) {
            MedicalService medicalService = medicalServiceServices.findMedicalServiceById(serviceId);
            return medicalTestRepository.findByHospitalAdmissionAndMedicalServiceAndDeletedIsFalseOrderByDateDesc(
                    hospitalAdmission, medicalService, pageable);
        }
        return medicalTestRepository.findByHospitalAdmissionAndDeletedIsFalseOrderByDateDesc(
                hospitalAdmission, pageable);
    }

    @Override
    public void deleteHospitalAdmissionMedicalTest(HospitalAdmission hospitalAdmission, UUID medicalTestId) {
        MedicalTest medicalTest = getMedicalTestById(medicalTestId);
        if (medicalTest.getHospitalAdmission() == null
                || !medicalTest.getHospitalAdmission().equals(hospitalAdmission)) {
            throw new BadRequestException("Invalid hospital admission", 400);
        }
        if (medicalTest.getState() == MedicalTestState.DONE) {
            throw new BadRequestException("Completed medical test cannot be deleted", 3001);
        }
        if (isPaid(medicalTest)) {
            throw new BadRequestException("Paid medical test cannot be deleted", 3000);
        }

        medicalTest.setDeleted(true);
        medicalTestRepository.save(medicalTest);
    }

    @Override
    public List<MedicalTest> getMedicalTestsByHospitalAdmissionAndDate(HospitalAdmission hospitalAdmission, LocalDate date) {
        return medicalTestRepository.findByHospitalAdmissionAndDateBetweenAndDeletedIsFalse(
                hospitalAdmission, date, date);
    }

    // An inpatient test has no examination record; its patient is on the admission.
    private PatientProfile patientProfileOf(MedicalTest medicalTest) {
        return medicalTest.getMedicalExaminationRecord() != null
                ? medicalTest.getMedicalExaminationRecord().getPatientProfile()
                : medicalTest.getHospitalAdmission().getPatientProfile();
    }

    private boolean isPaid(MedicalTest medicalTest) {
        return Optional.ofNullable(medicalTest.getTransaction())
                .map(t -> t.getStatus() == TransactionStatus.SUCCESS)
                .orElse(false);
    }

    private MedicalTest updateStateMedicalTest(MedicalTest medicalTest, MedicalTestState state) {
        medicalTest.setState(state);
        return medicalTestRepository.save(medicalTest);
    }

    private MedicalTest getMedicalTestById(UUID medicalTestId) {
        return medicalTestRepository.findById(medicalTestId)
                .orElseThrow(() -> new NotFoundException("Not found medical test"));
    }

    private Room getLabRoomById(Integer roomId) {
        return getLabRoomById(roomId, false);
    }

    private Room getLabRoomById(Integer roomId, boolean forUpdate) {
        if (roomId == null) {
            throw new BadRequestException("Invalid room id", 400);
        }
        Room room = forUpdate ? roomServices.findRoomByIdForUpdate(roomId) : roomServices.findRoomById(roomId);
        if (room.getRoomType() != RoomType.LABORATORY_ROOM_NORMAL
                && room.getRoomType() != RoomType.LABORATORY_ROOM_ADMISSION) {
            throw new BadRequestException("Invalid room type", 400);
        }
        return room;
    }
}
