package com.Hospital.api.modules.examination.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.booking.service.IBookingServices;
import com.Hospital.api.modules.examination.constant.MedicalExamState;
import com.Hospital.api.modules.examination.dto.request.UpdateMedicalRecordRequest;
import com.Hospital.api.modules.examination.entity.Icd10Code;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.examination.repository.MedicalExaminationRepository;
import com.Hospital.api.modules.examination.repository.MedicalTestRepository;
import com.Hospital.api.modules.examination.service.impl.DiagnosisEnricher;
import com.Hospital.api.modules.examination.service.impl.MedicalExamServicesImpl;
import com.Hospital.api.modules.inpatient.dto.request.HospitalAdmissionRequest;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.repository.HospitalAdmissionRepository;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.patient.repository.PatientProfileRepository;
import com.Hospital.api.modules.patient.service.IPatientProfileServices;
import com.Hospital.api.modules.patient.service.IPatientServices;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.pharmacy.service.IPrescriptionItemServices;
import com.Hospital.api.modules.pharmacy.service.IPrescriptionServices;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.schedule.service.IScheduleDoctorServices;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MedicalExamServiceTest {

    @Mock
    private IBookingServices bookingServices;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private PatientProfileRepository patientProfileRepository;
    @Mock
    private MedicalTestRepository medicalTestRepository;
    @Mock
    private MedicalExaminationRepository medicalExaminationRepository;
    @Mock
    private IDoctorServices doctorServices;
    @Mock
    private IPatientServices patientServices;
    @Mock
    private IPatientProfileServices profileServices;
    @Mock
    private IAccountServices accountServices;
    @Mock
    private HospitalAdmissionRepository hospitalAdmissionRepository;
    @Mock
    private IMedicalTestServices medicalTestServices;
    @Mock
    private IPrescriptionServices prescriptionServices;
    @Mock
    private IScheduleDoctorServices scheduleDoctorServices;
    @Mock
    private IPrescriptionItemServices prescriptionItemServices;
    @Mock
    private DiagnosisEnricher diagnosisEnricher;

    @InjectMocks
    private MedicalExamServicesImpl service;

    private Doctor me;
    private Doctor colleague;
    private Department department;
    private DoctorSchedule schedule;
    private MedicalExaminationRecord record;

    @BeforeEach
    void setUp() {
        department = new Department();
        department.setDepartmentId(1);
        me = new Doctor();
        me.setStaffId(UUID.randomUUID());
        me.setDepartment(department);
        colleague = new Doctor();
        colleague.setStaffId(UUID.randomUUID());
        colleague.setDepartment(department);

        schedule = new DoctorSchedule();
        schedule.setDoctorScheduleId(UUID.randomUUID());
        schedule.setDoctor(me);
        schedule.setDate(LocalDate.now(DateCommon.ZONE));
        record = new MedicalExaminationRecord();
        record.setMedicalExaminationRecordId(UUID.randomUUID());
        record.setDoctorSchedule(schedule);
        record.setState(MedicalExamState.WAITING);
        when(medicalExaminationRepository.findById(record.getMedicalExaminationRecordId()))
                .thenReturn(Optional.of(record));
    }

    @Test
    @DisplayName("A doctor cannot open another doctor's record")
    void notYourRecord() {
        when(doctorServices.getDoctorByToken("t")).thenReturn(colleague);

        assertThatThrownBy(() -> service.doctorGetMedicalTests("t", record.getMedicalExaminationRecordId()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("A deleted record is treated as unusable")
    void deletedRecord() {
        record.setDeleted(true);
        when(doctorServices.getDoctorByToken("t")).thenReturn(me);

        assertThatThrownBy(() -> service.doctorGetMedicalTests("t", record.getMedicalExaminationRecordId()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Deleting a test that belongs to a different record is rejected")
    void deleteTest_otherRecord() {
        when(doctorServices.getDoctorByToken("t")).thenReturn(me);
        MedicalExaminationRecord other = new MedicalExaminationRecord();
        other.setMedicalExaminationRecordId(UUID.randomUUID());
        MedicalTest test = new MedicalTest();
        test.setMedicalTestId(UUID.randomUUID());
        test.setMedicalExaminationRecord(other);
        when(medicalTestRepository.findById(test.getMedicalTestId())).thenReturn(Optional.of(test));

        assertThatThrownBy(() -> service.doctorDeleteMedicalTest(
                "t", record.getMedicalExaminationRecordId(), test.getMedicalTestId()))
                .isInstanceOf(BadRequestException.class);
        assertThat(test.isDeleted()).isFalse();
    }

    @Test
    @DisplayName("A paid test cannot be deleted")
    void deleteTest_paid() {
        when(doctorServices.getDoctorByToken("t")).thenReturn(me);
        MedicalTest test = new MedicalTest();
        test.setMedicalTestId(UUID.randomUUID());
        test.setMedicalExaminationRecord(record);
        Transaction transaction = new Transaction();
        transaction.setStatus(TransactionStatus.SUCCESS);
        test.setTransaction(transaction);
        when(medicalTestRepository.findById(test.getMedicalTestId())).thenReturn(Optional.of(test));

        assertThatThrownBy(() -> service.doctorDeleteMedicalTest(
                "t", record.getMedicalExaminationRecordId(), test.getMedicalTestId()))
                .isInstanceOf(BadRequestException.class);
        verify(medicalTestRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deleting an unknown test throws NotFound")
    void deleteTest_unknown() {
        when(doctorServices.getDoctorByToken("t")).thenReturn(me);
        UUID unknown = UUID.randomUUID();
        when(medicalTestRepository.findById(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.doctorDeleteMedicalTest(
                "t", record.getMedicalExaminationRecordId(), unknown))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("A re-examination date in the past is rejected")
    void update_pastReExamination() {
        when(doctorServices.getDoctorByToken("t")).thenReturn(me);
        UpdateMedicalRecordRequest request = new UpdateMedicalRecordRequest(
                "cough", "cold", LocalDate.now(DateCommon.ZONE).minusDays(1), null);

        assertThatThrownBy(() -> service.doctorUpdateMedicalRecord(
                "t", record.getMedicalExaminationRecordId(), request))
                .isInstanceOf(BadRequestException.class);
        verify(medicalExaminationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Completing an examination in progress sets its state to DONE")
    void complete() {
        record.setState(MedicalExamState.PROCESSING);
        when(doctorServices.getDoctorByToken("t")).thenReturn(me);
        when(medicalExaminationRepository.save(record)).thenReturn(record);

        service.completeMedicalExamination("t", record.getMedicalExaminationRecordId());

        assertThat(record.getState()).isEqualTo(MedicalExamState.DONE);
    }

    @Test
    @DisplayName("A waiting or done examination cannot be completed")
    void complete_notProcessing() {
        when(doctorServices.getDoctorByToken("t")).thenReturn(me);
        for (MedicalExamState state : List.of(MedicalExamState.WAITING, MedicalExamState.DONE)) {
            record.setState(state);

            assertThatThrownBy(() -> service.completeMedicalExamination("t", record.getMedicalExaminationRecordId()))
                    .isInstanceOf(BadRequestException.class);
            assertThat(record.getState()).isEqualTo(state);
        }
        verify(medicalExaminationRepository, never()).save(any());
    }

    @Test
    @DisplayName("A done examination cannot be accepted again")
    void accept_done() {
        record.setState(MedicalExamState.DONE);
        when(doctorServices.getDoctorByToken("t")).thenReturn(colleague);

        assertThatThrownBy(() -> service.acceptMedicalExamination(
                "t", record.getMedicalExaminationRecordId(), UUID.randomUUID()))
                .isInstanceOf(BadRequestException.class);
        assertThat(record.getState()).isEqualTo(MedicalExamState.DONE);
        verify(medicalExaminationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Tests and medicines cannot be added or removed once the examination is done")
    void done_blocksTestsAndMedicines() {
        record.setState(MedicalExamState.DONE);
        record.setPrescription(new Prescription());
        when(doctorServices.getDoctorByToken("t")).thenReturn(me);
        UUID id = record.getMedicalExaminationRecordId();

        assertThatThrownBy(() -> service.doctorCreateMedicalTest("t", id, null))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.doctorDeleteMedicalTest("t", id, UUID.randomUUID()))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.doctorAddMedicine("t", id, null))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.doctorDeleteMedicine("t", id, UUID.randomUUID()))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(medicalTestServices, prescriptionServices, prescriptionItemServices);
        verify(medicalTestRepository, never()).findById(any());
    }

    @Test
    @DisplayName("A colleague in the same department may take over a record from the last two days")
    void accept_sameDepartment() {
        when(doctorServices.getDoctorByToken("t")).thenReturn(colleague);
        DoctorSchedule target = new DoctorSchedule();
        target.setDoctorScheduleId(UUID.randomUUID());
        target.setDoctor(colleague);
        when(scheduleDoctorServices.doctorGetScheduleById("t", target.getDoctorScheduleId())).thenReturn(target);
        when(medicalExaminationRepository.save(record)).thenReturn(record);

        service.acceptMedicalExamination("t", record.getMedicalExaminationRecordId(), target.getDoctorScheduleId());

        assertThat(record.getDoctorSchedule()).isSameAs(target);
        assertThat(record.getPreviousDoctorScheduleId()).isEqualTo(schedule.getDoctorScheduleId());
        assertThat(record.getState()).isEqualTo(MedicalExamState.PROCESSING);
    }

    @Test
    @DisplayName("Taking over a record from three days ago is rejected")
    void accept_tooOld() {
        schedule.setDate(LocalDate.now(DateCommon.ZONE).minusDays(3));
        when(doctorServices.getDoctorByToken("t")).thenReturn(colleague);

        assertThatThrownBy(() -> service.acceptMedicalExamination(
                "t", record.getMedicalExaminationRecordId(), UUID.randomUUID()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("A doctor from another department cannot take over a record")
    void accept_otherDepartment() {
        Department otherDepartment = new Department();
        otherDepartment.setDepartmentId(2);
        colleague.setDepartment(otherDepartment);
        when(doctorServices.getDoctorByToken("t")).thenReturn(colleague);

        assertThatThrownBy(() -> service.acceptMedicalExamination(
                "t", record.getMedicalExaminationRecordId(), UUID.randomUUID()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Updating a record stores the ICD-10 code returned by the enricher")
    void update_setsIcd10() {
        when(doctorServices.getDoctorByToken("t")).thenReturn(me);
        givenPatientAndService();
        Icd10Code icd10 = mock(Icd10Code.class);
        when(diagnosisEnricher.enrich("J18.9", "viem phoi")).thenReturn(icd10);
        UpdateMedicalRecordRequest request = new UpdateMedicalRecordRequest(
                "ho", "viem phoi", null, "J18.9");

        service.doctorUpdateMedicalRecord("t", record.getMedicalExaminationRecordId(), request);

        assertThat(record.getIcd10()).isSameAs(icd10);
        verify(medicalExaminationRepository).save(record);
    }

    @Test
    @DisplayName("An unknown ICD-10 code on update saves nothing")
    void update_unknownIcd10() {
        when(doctorServices.getDoctorByToken("t")).thenReturn(me);
        when(diagnosisEnricher.enrich("X99.9", "cold"))
                .thenThrow(new BadRequestException("ICD-10 code not found"));
        UpdateMedicalRecordRequest request = new UpdateMedicalRecordRequest("cough", "cold", null, "X99.9");

        assertThatThrownBy(() -> service.doctorUpdateMedicalRecord(
                "t", record.getMedicalExaminationRecordId(), request))
                .isInstanceOf(BadRequestException.class);
        verify(medicalExaminationRepository, never()).save(any());
        assertThat(record.getDiagnosis()).isNull();
    }

    @Test
    @DisplayName("A hospital admission and its record get the same ICD-10 code from one lookup")
    void admission_setsIcd10() {
        when(doctorServices.getDoctorByToken("t")).thenReturn(me);
        givenPatientAndService();
        Icd10Code icd10 = mock(Icd10Code.class);
        when(diagnosisEnricher.enrich("J18.9", "viem phoi")).thenReturn(icd10);
        HospitalAdmissionRequest request = new HospitalAdmissionRequest(
                LocalDate.now(DateCommon.ZONE), "viem phoi", "ho", null, null, "J18.9");

        service.doctorHospitalAdmission("t", record.getMedicalExaminationRecordId(), request);

        ArgumentCaptor<HospitalAdmission> saved = ArgumentCaptor.forClass(HospitalAdmission.class);
        verify(hospitalAdmissionRepository).save(saved.capture());
        assertThat(saved.getValue().getIcd10()).isSameAs(icd10);
        assertThat(record.getIcd10()).isSameAs(icd10);
        verify(diagnosisEnricher, times(1)).enrich(any(), any());
    }

    @Test
    @DisplayName("An unknown ICD-10 code on admission saves nothing")
    void admission_unknownIcd10() {
        when(doctorServices.getDoctorByToken("t")).thenReturn(me);
        when(diagnosisEnricher.enrich("X99.9", "cold"))
                .thenThrow(new BadRequestException("ICD-10 code not found"));
        HospitalAdmissionRequest request = new HospitalAdmissionRequest(
                LocalDate.now(DateCommon.ZONE), "cold", "cough", null, null, "X99.9");

        assertThatThrownBy(() -> service.doctorHospitalAdmission(
                "t", record.getMedicalExaminationRecordId(), request))
                .isInstanceOf(BadRequestException.class);
        verify(hospitalAdmissionRepository, never()).save(any());
        verify(medicalExaminationRepository, never()).save(any());
    }

    private void givenPatientAndService() {
        MedicalService medicalService = new MedicalService();
        medicalService.setDepartment(department);
        schedule.setMedicalService(medicalService);
        Patient patient = new Patient();
        patient.setPatientCode("PC1");
        record.setPatient(patient);
        PatientProfile profile = new PatientProfile();
        profile.setFullName("Nguyen Van A");
        record.setPatientProfile(profile);
    }
}
