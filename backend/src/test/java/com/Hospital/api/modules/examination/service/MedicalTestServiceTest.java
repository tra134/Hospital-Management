package com.Hospital.api.modules.examination.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.modules.staff.entity.Cashier;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.exception.AccessDeniedException;
import com.Hospital.api.integration.cloudinary.ICloudinaryServices;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.examination.constant.MedicalTestState;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.examination.repository.MedicalTestRepository;
import com.Hospital.api.modules.examination.service.impl.MedicalTestServicesImpl;
import com.Hospital.api.modules.examination.dto.request.CompleteMedicalTestRequest;
import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.payment.constant.PaymentMethod;
import com.Hospital.api.modules.payment.dto.request.PayMedicalTestRequest;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.organization.repository.RoomRepository;
import com.Hospital.api.modules.organization.service.IMedicalServiceServices;
import com.Hospital.api.modules.organization.service.IRoomServices;
import com.Hospital.api.modules.patient.service.IPatientServices;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.service.IPaymentServices;
import com.Hospital.api.modules.staff.entity.LaboratoryTechnician;
import com.Hospital.api.modules.staff.service.ILaboratoryTechnicianServices;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.Hospital.api.modules.examination.dto.request.CreateMedicalTestRequest;
import com.Hospital.api.modules.notification.constant.StaffNotificationRole;
import com.Hospital.api.modules.notification.constant.StaffNotificationType;
import com.Hospital.api.modules.notification.event.StaffNotificationEvent;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.staff.entity.Doctor;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MedicalTestServiceTest {

    @Mock
    private IMedicalServiceServices medicalServiceServices;
    @Mock
    private MedicalTestRepository medicalTestRepository;
    @Mock
    private ILaboratoryTechnicianServices laboratoryTechnicianServices;
    @Mock
    private ICloudinaryServices cloudinaryServices;
    @Mock
    private IPaymentServices paymentServices;
    @Mock
    private IPatientServices patientServices;
    @Mock
    private IRoomServices roomServices;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private IAccountServices accountServices;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private MedicalTestServicesImpl service;

    private MedicalTest test(MedicalTestState state) {
        MedicalTest test = new MedicalTest();
        test.setMedicalTestId(UUID.randomUUID());
        test.setState(state);
        when(medicalTestRepository.findById(test.getMedicalTestId())).thenReturn(Optional.of(test));
        return test;
    }

    @Test
    @DisplayName("Accepting a paid waiting test assigns the technician and starts processing")
    void accept_waiting() {
        MedicalTest test = test(MedicalTestState.WAITING);
        test.setTransaction(transaction(TransactionStatus.SUCCESS));
        LaboratoryTechnician technician = new LaboratoryTechnician();
        when(laboratoryTechnicianServices.getLaboratoryTechnicianByToken("t")).thenReturn(technician);
        when(medicalTestRepository.save(test)).thenReturn(test);

        MedicalTest result = service.acceptMedicalTest("t", test.getMedicalTestId());

        assertThat(result.getState()).isEqualTo(MedicalTestState.PROCESSING);
        assertThat(result.getLaboratoryTechnician()).isSameAs(technician);
    }

    @Test
    @DisplayName("A test that is already processing cannot be accepted again")
    void accept_notWaiting() {
        MedicalTest test = test(MedicalTestState.PROCESSING);

        assertThatThrownBy(() -> service.acceptMedicalTest("t", test.getMedicalTestId()))
                .isInstanceOf(BadRequestException.class);
        verify(medicalTestRepository, never()).save(any());
    }

    @Test
    @DisplayName("An unpaid outpatient test cannot be accepted")
    void accept_unpaid() {
        MedicalTest test = test(MedicalTestState.WAITING);
        test.setTransaction(transaction(TransactionStatus.PENDING));
        when(laboratoryTechnicianServices.getLaboratoryTechnicianByToken("t")).thenReturn(technician());

        assertThatThrownBy(() -> service.acceptMedicalTest("t", test.getMedicalTestId()))
                .isInstanceOf(BadRequestException.class);
        assertThat(test.getState()).isEqualTo(MedicalTestState.WAITING);
        verify(medicalTestRepository, never()).save(any());
    }

    @Test
    @DisplayName("An unpaid test of an open admission can be accepted; it is billed at discharge")
    void accept_openAdmission() {
        MedicalTest test = test(MedicalTestState.WAITING);
        HospitalAdmission admission = new HospitalAdmission();
        admission.setState(HospitalAdmissionState.BEING_TREATED);
        admission.setPaidDischargeFee(false);
        test.setHospitalAdmission(admission);
        when(laboratoryTechnicianServices.getLaboratoryTechnicianByToken("t")).thenReturn(technician());
        when(medicalTestRepository.save(test)).thenReturn(test);

        assertThat(service.acceptMedicalTest("t", test.getMedicalTestId()).getState())
                .isEqualTo(MedicalTestState.PROCESSING);
    }

    @Test
    @DisplayName("An unpaid test of an admission whose discharge fee is paid cannot be accepted")
    void accept_closedAdmission() {
        MedicalTest test = test(MedicalTestState.WAITING);
        HospitalAdmission admission = new HospitalAdmission();
        admission.setState(HospitalAdmissionState.BEING_TREATED);
        admission.setPaidDischargeFee(true);
        test.setHospitalAdmission(admission);
        when(laboratoryTechnicianServices.getLaboratoryTechnicianByToken("t")).thenReturn(technician());

        assertThatThrownBy(() -> service.acceptMedicalTest("t", test.getMedicalTestId()))
                .isInstanceOf(BadRequestException.class);
        verify(medicalTestRepository, never()).save(any());
    }

    @Test
    @DisplayName("Only a processing test can be completed")
    void complete_notProcessing() {
        MedicalTest test = test(MedicalTestState.WAITING);
        when(laboratoryTechnicianServices.getLaboratoryTechnicianByToken("t")).thenReturn(technician());

        assertThatThrownBy(() -> service.completeMedicalTest(
                "t", test.getMedicalTestId(), new CompleteMedicalTestRequest(null, "ok")))
                .isInstanceOf(BadRequestException.class);
        verify(cloudinaryServices, never()).uploadFile(any(MultipartFile.class));
        assertThat(test.getState()).isEqualTo(MedicalTestState.WAITING);
    }

    @Test
    @DisplayName("A test taken by one technician cannot be completed by another")
    void complete_otherTechnician() {
        MedicalTest test = test(MedicalTestState.PROCESSING);
        test.setLaboratoryTechnician(technician());
        when(laboratoryTechnicianServices.getLaboratoryTechnicianByToken("t")).thenReturn(technician());

        assertThatThrownBy(() -> service.completeMedicalTest(
                "t", test.getMedicalTestId(), new CompleteMedicalTestRequest(null, "ok")))
                .isInstanceOf(BadRequestException.class);
        verify(cloudinaryServices, never()).uploadFile(any(MultipartFile.class));
        assertThat(test.getState()).isEqualTo(MedicalTestState.PROCESSING);
    }

    @Test
    @DisplayName("The technician who took a processing test can complete it")
    void complete_ok() throws Exception {
        MedicalTest test = test(MedicalTestState.PROCESSING);
        LaboratoryTechnician technician = technician();
        test.setLaboratoryTechnician(technician);
        when(laboratoryTechnicianServices.getLaboratoryTechnicianByToken("t")).thenReturn(technician);
        when(cloudinaryServices.uploadFile((MultipartFile) null)).thenReturn("url");

        service.completeMedicalTest("t", test.getMedicalTestId(), new CompleteMedicalTestRequest(null, "ok"));

        assertThat(test.getState()).isEqualTo(MedicalTestState.DONE);
        assertThat(test.getResultFileUrl()).isEqualTo("url");
    }

    @Test
    @DisplayName("Looking up an unpaid inpatient test reads the patient from the admission")
    void patientDetails_inpatient() {
        Account owner = account();
        PatientProfile profile = profile(owner, false);
        profile.setFullName("Nguyen Van A");
        HospitalAdmission admission = new HospitalAdmission();
        admission.setPatientProfile(profile);
        MedicalTest test = new MedicalTest();
        test.setMedicalService(new MedicalService());
        test.setHospitalAdmission(admission);
        when(medicalTestRepository.findByMedicalTestCodeAndDeletedIsFalse("MT1")).thenReturn(Optional.of(test));
        when(accountServices.findAccountByToken("t")).thenReturn(owner);

        var result = service.patientGetMedicalTestDetails("t", "MT1");

        assertThat(result.patientProfile().fullName()).isEqualTo("Nguyen Van A");
    }

    private MedicalTest testOwnedBy(Account owner) {
        HospitalAdmission admission = new HospitalAdmission();
        admission.setPatientProfile(profile(owner, false));
        MedicalTest test = new MedicalTest();
        test.setMedicalService(new MedicalService());
        test.setHospitalAdmission(admission);
        return test;
    }

    @Test
    @DisplayName("A patient cannot read another patient's medical test")
    void patientDetails_otherAccountDenied() {
        when(medicalTestRepository.findByMedicalTestCodeAndDeletedIsFalse("MT1"))
                .thenReturn(Optional.of(testOwnedBy(account())));
        when(accountServices.findAccountByToken("t")).thenReturn(account());

        assertThatThrownBy(() -> service.patientGetMedicalTestDetails("t", "MT1"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("A staff member can read any medical test")
    void patientDetails_staffAllowed() {
        Account staffAccount = account();
        staffAccount.setStaff(new Cashier());
        when(medicalTestRepository.findByMedicalTestCodeAndDeletedIsFalse("MT1"))
                .thenReturn(Optional.of(testOwnedBy(account())));
        when(accountServices.findAccountByToken("t")).thenReturn(staffAccount);

        assertThat(service.patientGetMedicalTestDetails("t", "MT1")).isNotNull();
    }

    @Test
    @DisplayName("An unknown medical test code is a 404, not a 400")
    void patientDetails_unknownCode() {
        when(accountServices.findAccountByToken("t")).thenReturn(account());
        when(medicalTestRepository.findByMedicalTestCodeAndDeletedIsFalse("NOPE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.patientGetMedicalTestDetails("t", "NOPE"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("A patient cannot pay a medical test in cash")
    void pay_cash() {
        PayMedicalTestRequest request = payRequest(PaymentMethod.CASH);

        assertThatThrownBy(() -> service.patientPayMedicalTest("t", request, "origin"))
                .isInstanceOf(BadRequestException.class);
        verify(paymentServices, never()).createMedicalTestTransaction(any(), any(), any());
        verify(paymentServices, never()).createMedicalTestPaymentUrl(any(), any());
    }

    @Test
    @DisplayName("A patient cannot pay a medical test of another account")
    void pay_notOwner() {
        givenOutpatientTest(account());
        when(accountServices.findAccountByToken("t")).thenReturn(account());

        assertThatThrownBy(() -> service.patientPayMedicalTest("t", payRequest(PaymentMethod.MOMO), "origin"))
                .isInstanceOf(BadRequestException.class);
        verify(paymentServices, never()).createMedicalTestTransaction(any(), any(), any());
    }

    @Test
    @DisplayName("The owner can pay their medical test online")
    void pay_owner() {
        Account owner = account();
        givenOutpatientTest(owner);
        when(accountServices.findAccountByToken("t")).thenReturn(owner);
        PayMedicalTestRequest request = payRequest(PaymentMethod.MOMO);
        Transaction transaction = new Transaction();
        when(paymentServices.createMedicalTestTransaction(request, "origin", null)).thenReturn(transaction);

        service.patientPayMedicalTest("t", request, "origin");

        verify(paymentServices).createMedicalTestPaymentUrl(transaction, request);
    }

    @Test
    @DisplayName("Next queue number advances by 5 but never past the last issued number")
    void nextQueueNumber_cappedAtMax() {
        Room room = new Room();
        room.setRoomType(RoomType.LABORATORY_ROOM_NORMAL);
        room.setMedicalTestQueueNumber(8);
        room.setMedicalTestQueueNumberMax(10);
        when(roomServices.findRoomByIdForUpdate(1)).thenReturn(room);

        Map<String, String> result = service.getNextQueueNumber(1);

        assertThat(result).containsEntry("current", "10").containsEntry("total", "10");
    }

    @Test
    @DisplayName("No next queue number when everyone has been called")
    void nextQueueNumber_noMore() {
        Room room = new Room();
        room.setRoomType(RoomType.LABORATORY_ROOM_NORMAL);
        room.setMedicalTestQueueNumber(10);
        room.setMedicalTestQueueNumberMax(10);
        when(roomServices.findRoomByIdForUpdate(1)).thenReturn(room);

        assertThatThrownBy(() -> service.getNextQueueNumber(1)).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Queue number is only available for laboratory rooms")
    void queueNumber_wrongRoomType() {
        Room room = new Room();
        room.setRoomType(RoomType.EXAMINATION_ROOM);
        when(roomServices.findRoomByIdForUpdate(1)).thenReturn(room);

        assertThatThrownBy(() -> service.getNextQueueNumber(1)).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("A completed inpatient test cannot be deleted")
    void deleteAdmissionTest_done() {
        HospitalAdmission admission = new HospitalAdmission();
        MedicalTest test = test(MedicalTestState.DONE);
        test.setHospitalAdmission(admission);

        assertThatThrownBy(() -> service.deleteHospitalAdmissionMedicalTest(admission, test.getMedicalTestId()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("A paid inpatient test cannot be deleted")
    void deleteAdmissionTest_paid() {
        HospitalAdmission admission = new HospitalAdmission();
        MedicalTest test = test(MedicalTestState.WAITING);
        test.setHospitalAdmission(admission);
        Transaction transaction = new Transaction();
        transaction.setStatus(TransactionStatus.SUCCESS);
        test.setTransaction(transaction);

        assertThatThrownBy(() -> service.deleteHospitalAdmissionMedicalTest(admission, test.getMedicalTestId()))
                .isInstanceOf(BadRequestException.class);
        assertThat(test.isDeleted()).isFalse();
    }

    @Test
    @DisplayName("An unpaid waiting inpatient test is soft-deleted")
    void deleteAdmissionTest_ok() {
        HospitalAdmission admission = new HospitalAdmission();
        MedicalTest test = test(MedicalTestState.WAITING);
        test.setHospitalAdmission(admission);

        service.deleteHospitalAdmissionMedicalTest(admission, test.getMedicalTestId());

        assertThat(test.isDeleted()).isTrue();
        verify(medicalTestRepository).save(test);
    }

    @Test
    @DisplayName("A test of another admission cannot be deleted")
    void deleteAdmissionTest_otherAdmission() {
        HospitalAdmission mine = new HospitalAdmission();
        mine.setHospitalAdmissionId(UUID.randomUUID());
        HospitalAdmission other = new HospitalAdmission();
        other.setHospitalAdmissionId(UUID.randomUUID());
        MedicalTest test = test(MedicalTestState.WAITING);
        test.setHospitalAdmission(other);

        assertThatThrownBy(() -> service.deleteHospitalAdmissionMedicalTest(mine, test.getMedicalTestId()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Patient test results come from one filtered query, sorted by date in the database")
    void patientResults_usesOneQuery() {
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 1, 31);
        MedicalTest test = new MedicalTest();
        test.setDate(LocalDate.of(2026, 1, 10));
        test.setTestResult("kept");
        Patient patient = new Patient();
        Account owner = account();
        patient.setPatientProfiles(List.of(profile(owner, false)));
        when(accountServices.findAccountByToken("t")).thenReturn(owner);
        when(patientServices.findPatientByPatientCode("P1")).thenReturn(patient);
        when(medicalTestRepository.findResultsByPatient(eq(patient), eq(from), eq(to), eq(7), any(Sort.class)))
                .thenReturn(List.of(test));

        var results = service.patientGetMedicalTestResults("t", "P1", from, to, "DESC", 7);

        assertThat(results).extracting(r -> r.testResult()).containsExactly("kept");
        ArgumentCaptor<Sort> sort = ArgumentCaptor.forClass(Sort.class);
        verify(medicalTestRepository).findResultsByPatient(eq(patient), eq(from), eq(to), eq(7), sort.capture());
        assertThat(sort.getValue().getOrderFor("date").isDescending()).isTrue();
    }

    @Test
    @DisplayName("The owner of a patient profile can read that patient's test results")
    void patientResults_owner() {
        LocalDate day = LocalDate.of(2026, 1, 10);
        MedicalTest test = new MedicalTest();
        test.setDate(day);
        test.setTestResult("mine");
        Patient patient = new Patient();
        Account owner = account();
        patient.setPatientProfiles(List.of(profile(account(), false), profile(owner, false)));
        when(accountServices.findAccountByToken("t")).thenReturn(owner);
        when(patientServices.findPatientByPatientCode("P1")).thenReturn(patient);
        when(medicalTestRepository.findResultsByPatient(eq(patient), eq(day), eq(day), eq(-1), any(Sort.class)))
                .thenReturn(List.of(test));

        var results = service.patientGetMedicalTestResults("t", "P1", day, day, "ASC", -1);

        assertThat(results).extracting(r -> r.testResult()).containsExactly("mine");
    }

    @Test
    @DisplayName("Another account cannot read a patient's test results")
    void patientResults_notOwner() {
        LocalDate day = LocalDate.of(2026, 1, 10);
        Patient patient = spy(new Patient());
        Account owner = account();
        // The caller's only link is a deleted profile, which must not count.
        Account caller = account();
        patient.setPatientProfiles(List.of(profile(owner, false), profile(caller, true)));
        when(accountServices.findAccountByToken("t")).thenReturn(caller);
        when(patientServices.findPatientByPatientCode("P1")).thenReturn(patient);

        assertThatThrownBy(() -> service.patientGetMedicalTestResults("t", "P1", day, day, "ASC", -1))
                .isInstanceOf(BadRequestException.class);
        verify(medicalTestRepository, never()).findResultsByPatient(any(), any(), any(), anyInt(), any());
    }

    private void givenOutpatientTest(Account owner) {
        MedicalExaminationRecord record = new MedicalExaminationRecord();
        record.setPatientProfile(profile(owner, false));
        MedicalTest test = new MedicalTest();
        test.setMedicalExaminationRecord(record);
        when(medicalTestRepository.findByMedicalTestCodeAndDeletedIsFalse("MT1")).thenReturn(Optional.of(test));
    }

    private PayMedicalTestRequest payRequest(PaymentMethod method) {
        return PayMedicalTestRequest.builder().referenceCode("MT1").paymentMethod(method).build();
    }

    private Transaction transaction(TransactionStatus status) {
        Transaction transaction = new Transaction();
        transaction.setStatus(status);
        return transaction;
    }

    private LaboratoryTechnician technician() {
        LaboratoryTechnician technician = new LaboratoryTechnician();
        technician.setStaffId(UUID.randomUUID());
        return technician;
    }

    private Account account() {
        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        return account;
    }

    private PatientProfile profile(Account account, boolean deleted) {
        PatientProfile profile = new PatientProfile();
        profile.setAccount(account);
        profile.setDeleted(deleted);
        return profile;
    }

    // ---- queue number lock and notifications ----

    private Room labRoom(int id, int max) {
        Room room = new Room();
        room.setRoomId(id);
        room.setRoomType(RoomType.LABORATORY_ROOM_NORMAL);
        room.setMedicalTestQueueNumberMax(max);
        return room;
    }

    private MedicalService givenService() {
        MedicalService medicalService = new MedicalService();
        medicalService.setServiceId(5);
        medicalService.setServiceName("Công thức máu");
        medicalService.setPrice(50_000);
        when(medicalServiceServices.findMedicalServiceById(5)).thenReturn(medicalService);
        return medicalService;
    }

    private List<StaffNotificationEvent> publishedEvents(int times) {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher, times(times)).publishEvent(captor.capture());
        return captor.getAllValues().stream().map(StaffNotificationEvent.class::cast).toList();
    }

    @Test
    @DisplayName("A new test takes its queue number from the room re-read under a row lock")
    void createTest_numbersUnderRowLock() {
        MedicalService medicalService = givenService();
        Room candidate = labRoom(9, 3);
        Room locked = labRoom(9, 7);   // another request already took 4..7 before the lock was granted
        when(roomRepository.findLaboratoryRoom(any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(candidate)));
        when(roomRepository.findByIdForUpdate(9)).thenReturn(Optional.of(locked));
        when(medicalTestRepository.save(any(MedicalTest.class))).thenAnswer(inv -> inv.getArgument(0));

        MedicalTest created = service.createMedicalTest(
                new CreateMedicalTestRequest(5, "n"), new MedicalExaminationRecord(), null);

        assertThat(created.getQueueNumber()).isEqualTo(8);
        assertThat(locked.getMedicalTestQueueNumberMax()).isEqualTo(8);
        assertThat(created.getRoom()).isSameAs(locked);
        verify(roomRepository).save(locked);
        assertThat(medicalService).isNotNull();
    }

    @Test
    @DisplayName("An outpatient test is announced to the lab and to the cashier")
    void createTest_outpatientNotifiesLabAndCashier() {
        givenService();
        when(roomRepository.findLaboratoryRoom(any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(labRoom(1, 0))));
        when(roomRepository.findByIdForUpdate(1)).thenReturn(Optional.of(labRoom(1, 0)));
        when(medicalTestRepository.save(any(MedicalTest.class))).thenAnswer(inv -> inv.getArgument(0));

        service.createMedicalTest(new CreateMedicalTestRequest(5, null), new MedicalExaminationRecord(), null);

        List<StaffNotificationEvent> events = publishedEvents(2);
        assertThat(events).extracting(StaffNotificationEvent::recipientRole)
                .containsExactly(StaffNotificationRole.LABORATORY_TECHNICIAN, StaffNotificationRole.CASHIER);
        assertThat(events).extracting(StaffNotificationEvent::type)
                .containsExactly(StaffNotificationType.MEDICAL_TEST_ORDERED, StaffNotificationType.PAYMENT_REQUIRED);
    }

    @Test
    @DisplayName("An inpatient test is billed at discharge, so only the lab is told")
    void createTest_inpatientNotifiesLabOnly() {
        givenService();
        Room admissionLab = labRoom(2, 0);
        admissionLab.setRoomType(RoomType.LABORATORY_ROOM_ADMISSION);
        when(roomRepository.findLaboratoryRoom(any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(admissionLab)));
        when(roomRepository.findByIdForUpdate(2)).thenReturn(Optional.of(admissionLab));
        when(medicalTestRepository.save(any(MedicalTest.class))).thenAnswer(inv -> inv.getArgument(0));

        service.createMedicalTest(new CreateMedicalTestRequest(5, null), null, new HospitalAdmission());

        assertThat(publishedEvents(1).get(0).recipientRole()).isEqualTo(StaffNotificationRole.LABORATORY_TECHNICIAN);
    }

    @Test
    @DisplayName("A finished result is sent to the doctor who ordered the test")
    void complete_notifiesOrderingDoctor() throws Exception {
        Doctor doctor = new Doctor();
        doctor.setStaffId(UUID.randomUUID());
        DoctorSchedule schedule = new DoctorSchedule();
        schedule.setDoctor(doctor);
        MedicalExaminationRecord record = new MedicalExaminationRecord();
        record.setDoctorSchedule(schedule);
        record.setPatientProfile(profile(account(), false));
        MedicalService medicalService = new MedicalService();
        medicalService.setServiceName("X-quang");

        MedicalTest test = test(MedicalTestState.PROCESSING);
        test.setMedicalExaminationRecord(record);
        test.setMedicalService(medicalService);
        LaboratoryTechnician technician = technician();
        test.setLaboratoryTechnician(technician);
        when(laboratoryTechnicianServices.getLaboratoryTechnicianByToken("t")).thenReturn(technician);
        when(cloudinaryServices.uploadFile((MultipartFile) null)).thenReturn("url");

        service.completeMedicalTest("t", test.getMedicalTestId(), new CompleteMedicalTestRequest(null, "ok"));

        StaffNotificationEvent event = publishedEvents(1).get(0);
        assertThat(event.recipientStaffId()).isEqualTo(doctor.getStaffId());
        assertThat(event.type()).isEqualTo(StaffNotificationType.MEDICAL_TEST_RESULT_READY);
        assertThat(event.referenceId()).isEqualTo(test.getMedicalTestId().toString());
    }

    @Test
    @DisplayName("A result of an inpatient test goes to the admission's doctor")
    void complete_inpatientNotifiesAdmissionDoctor() throws Exception {
        Doctor doctor = new Doctor();
        doctor.setStaffId(UUID.randomUUID());
        HospitalAdmission admission = new HospitalAdmission();
        admission.setDoctor(doctor);
        admission.setPatientProfile(profile(account(), false));
        MedicalService medicalService = new MedicalService();
        medicalService.setServiceName("Siêu âm");

        MedicalTest test = test(MedicalTestState.PROCESSING);
        test.setHospitalAdmission(admission);
        test.setMedicalService(medicalService);
        LaboratoryTechnician technician = technician();
        test.setLaboratoryTechnician(technician);
        when(laboratoryTechnicianServices.getLaboratoryTechnicianByToken("t")).thenReturn(technician);
        when(cloudinaryServices.uploadFile((MultipartFile) null)).thenReturn("url");

        service.completeMedicalTest("t", test.getMedicalTestId(), new CompleteMedicalTestRequest(null, "ok"));

        assertThat(publishedEvents(1).get(0).recipientStaffId()).isEqualTo(doctor.getStaffId());
    }
}
