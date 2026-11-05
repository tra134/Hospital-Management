package com.Hospital.api.modules.examination.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.booking.service.IBookingServices;
import com.Hospital.api.modules.examination.constant.MedicalExamState;
import com.Hospital.api.modules.examination.dto.request.UpdateMedicalRecordRequest;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.examination.repository.MedicalExaminationRepository;
import com.Hospital.api.modules.examination.repository.MedicalTestRepository;
import com.Hospital.api.modules.examination.service.impl.MedicalExamServicesImpl;
import com.Hospital.api.modules.inpatient.repository.HospitalAdmissionRepository;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.patient.repository.PatientProfileRepository;
import com.Hospital.api.modules.patient.service.IPatientProfileServices;
import com.Hospital.api.modules.patient.service.IPatientServices;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.entity.Transaction;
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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
                "cough", "cold", LocalDate.now(DateCommon.ZONE).minusDays(1));

        assertThatThrownBy(() -> service.doctorUpdateMedicalRecord(
                "t", record.getMedicalExaminationRecordId(), request))
                .isInstanceOf(BadRequestException.class);
        verify(medicalExaminationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Completing an examination sets its state to DONE")
    void complete() {
        when(doctorServices.getDoctorByToken("t")).thenReturn(me);
        when(medicalExaminationRepository.save(record)).thenReturn(record);

        service.completeMedicalExamination("t", record.getMedicalExaminationRecordId());

        assertThat(record.getState()).isEqualTo(MedicalExamState.DONE);
    }

    @Test
    @DisplayName("A colleague in the same department may take over a record from the last two days")
    void accept_sameDepartment() {
        when(doctorServices.getDoctorByToken("t")).thenReturn(colleague);
        DoctorSchedule target = new DoctorSchedule();
        target.setDoctorScheduleId(UUID.randomUUID());
        target.setDoctor(colleague);
        when(scheduleDoctorServices.getDoctorScheduleByIdForAccept(target.getDoctorScheduleId())).thenReturn(target);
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
}
