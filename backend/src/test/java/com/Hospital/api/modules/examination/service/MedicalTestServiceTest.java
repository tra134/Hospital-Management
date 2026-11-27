package com.Hospital.api.modules.examination.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.integration.cloudinary.ICloudinaryServices;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.examination.constant.MedicalTestState;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.examination.repository.MedicalTestRepository;
import com.Hospital.api.modules.examination.service.impl.MedicalTestServicesImpl;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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
    @DisplayName("Accepting a waiting test assigns the technician and starts processing")
    void accept_waiting() {
        MedicalTest test = test(MedicalTestState.WAITING);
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
    @DisplayName("Next queue number advances by 5 but never past the last issued number")
    void nextQueueNumber_cappedAtMax() {
        Room room = new Room();
        room.setRoomType(RoomType.LABORATORY_ROOM_NORMAL);
        room.setMedicalTestQueueNumber(8);
        room.setMedicalTestQueueNumberMax(10);
        when(roomServices.findRoomById(1)).thenReturn(room);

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
        when(roomServices.findRoomById(1)).thenReturn(room);

        assertThatThrownBy(() -> service.getNextQueueNumber(1)).isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Queue number is only available for laboratory rooms")
    void queueNumber_wrongRoomType() {
        Room room = new Room();
        room.setRoomType(RoomType.EXAMINATION_ROOM);
        when(roomServices.findRoomById(1)).thenReturn(room);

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
    @DisplayName("Patient test results exclude deleted tests")
    void patientResults_excludesDeleted() {
        LocalDate day = LocalDate.of(2026, 1, 10);
        MedicalTest kept = new MedicalTest();
        kept.setDate(day);
        kept.setTestResult("kept");
        MedicalTest deleted = new MedicalTest();
        deleted.setDate(day);
        deleted.setTestResult("deleted");
        deleted.setDeleted(true);
        MedicalExaminationRecord record = new MedicalExaminationRecord();
        record.setMedicalTest(List.of(kept, deleted));
        Patient patient = new Patient();
        patient.setMedicalExaminationRecords(List.of(record));
        Account owner = account();
        patient.setPatientProfiles(List.of(profile(owner, false)));
        when(accountServices.findAccountByToken("t")).thenReturn(owner);
        when(patientServices.findPatientByPatientCode("P1")).thenReturn(patient);

        var results = service.patientGetMedicalTestResults("t", "P1", day, day, "ASC", -1);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).testResult()).isEqualTo("kept");
    }

    @Test
    @DisplayName("The owner of a patient profile can read that patient's test results")
    void patientResults_owner() {
        LocalDate day = LocalDate.of(2026, 1, 10);
        MedicalTest test = new MedicalTest();
        test.setDate(day);
        test.setTestResult("mine");
        MedicalExaminationRecord record = new MedicalExaminationRecord();
        record.setMedicalTest(List.of(test));
        Patient patient = new Patient();
        patient.setMedicalExaminationRecords(List.of(record));
        Account owner = account();
        patient.setPatientProfiles(List.of(profile(account(), false), profile(owner, false)));
        when(accountServices.findAccountByToken("t")).thenReturn(owner);
        when(patientServices.findPatientByPatientCode("P1")).thenReturn(patient);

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
        verify(patient, never()).getMedicalExaminationRecords();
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
}
