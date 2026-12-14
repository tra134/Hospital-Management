package com.Hospital.api.modules.followup.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.integration.firebase.AccountPushSender;
import com.Hospital.api.integration.msgraph.IMSGraphServices;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.followup.constant.FollowUpSource;
import com.Hospital.api.modules.followup.constant.FollowUpState;
import com.Hospital.api.modules.followup.dto.response.FollowUpReminderResponse;
import com.Hospital.api.modules.followup.entity.FollowUpReminder;
import com.Hospital.api.modules.followup.repository.FollowUpReminderRepository;
import com.Hospital.api.modules.followup.service.impl.FollowUpReminderServicesImpl;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.staff.entity.Doctor;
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
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FollowUpReminderServiceTest {
    private static final LocalDate TODAY = LocalDate.now(DateCommon.ZONE);

    @Mock
    private FollowUpReminderRepository reminderRepository;
    @Mock
    private IAccountServices accountServices;
    @Mock
    private IMSGraphServices msGraphServices;
    @Mock
    private AccountPushSender pushSender;

    @InjectMocks
    private FollowUpReminderServicesImpl service;

    private PatientProfile profile;
    private MedicalExaminationRecord record;

    @BeforeEach
    void setUp() {
        profile = new PatientProfile();
        profile.setPatientProfileId(UUID.randomUUID());
        profile.setFullName("Nguyễn Văn A");
        profile.setEmail("a@example.com");

        Department department = new Department();
        department.setDepartmentName("Tim mạch");
        MedicalService medicalService = new MedicalService();
        medicalService.setDepartment(department);
        Doctor doctor = new Doctor();
        doctor.setFullName("BS Tâm");
        DoctorSchedule schedule = new DoctorSchedule();
        schedule.setDoctor(doctor);
        schedule.setMedicalService(medicalService);

        record = new MedicalExaminationRecord();
        record.setMedicalExaminationRecordId(UUID.randomUUID());
        record.setPatientProfile(profile);
        record.setDoctorSchedule(schedule);
    }

    private FollowUpReminder pending(LocalDate date) {
        FollowUpReminder reminder = new FollowUpReminder();
        reminder.setFollowUpReminderId(UUID.randomUUID());
        reminder.setPatientProfile(profile);
        reminder.setFollowUpDate(date);
        reminder.setState(FollowUpState.PENDING);
        return reminder;
    }

    // ---- sync ----

    @Test
    @DisplayName("A re-examination date on a record creates a pending reminder with the department and doctor")
    void sync_createsReminder() {
        record.setReExaminationDate(TODAY.plusDays(10));

        service.syncFromMedicalRecord(record);

        ArgumentCaptor<FollowUpReminder> saved = ArgumentCaptor.forClass(FollowUpReminder.class);
        verify(reminderRepository).save(saved.capture());
        FollowUpReminder reminder = saved.getValue();
        assertThat(reminder.getSourceType()).isEqualTo(FollowUpSource.MEDICAL_EXAMINATION);
        assertThat(reminder.getSourceId()).isEqualTo(record.getMedicalExaminationRecordId());
        assertThat(reminder.getFollowUpDate()).isEqualTo(TODAY.plusDays(10));
        assertThat(reminder.getState()).isEqualTo(FollowUpState.PENDING);
        assertThat(reminder.getDepartmentName()).isEqualTo("Tim mạch");
        assertThat(reminder.getDoctorName()).isEqualTo("BS Tâm");
        assertThat(reminder.getPatientProfile()).isSameAs(profile);
    }

    @Test
    @DisplayName("Moving the date updates the same reminder and makes it pending again")
    void sync_movesDate() {
        FollowUpReminder existing = pending(TODAY.plusDays(5));
        existing.setState(FollowUpState.SENT);
        when(reminderRepository.findBySourceTypeAndSourceId(FollowUpSource.MEDICAL_EXAMINATION,
                record.getMedicalExaminationRecordId())).thenReturn(Optional.of(existing));
        record.setReExaminationDate(TODAY.plusDays(20));

        service.syncFromMedicalRecord(record);

        assertThat(existing.getFollowUpDate()).isEqualTo(TODAY.plusDays(20));
        assertThat(existing.getState()).isEqualTo(FollowUpState.PENDING);
        assertThat(existing.getSentAt()).isNull();
        verify(reminderRepository).save(existing);
    }

    @Test
    @DisplayName("Saving the same date again changes nothing")
    void sync_sameDate() {
        FollowUpReminder existing = pending(TODAY.plusDays(5));
        existing.setState(FollowUpState.SENT);
        when(reminderRepository.findBySourceTypeAndSourceId(any(), any())).thenReturn(Optional.of(existing));
        record.setReExaminationDate(TODAY.plusDays(5));

        service.syncFromMedicalRecord(record);

        assertThat(existing.getState()).isEqualTo(FollowUpState.SENT);
        verify(reminderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Removing the date cancels a pending reminder")
    void sync_removedDateCancels() {
        FollowUpReminder existing = pending(TODAY.plusDays(5));
        when(reminderRepository.findBySourceTypeAndSourceId(any(), any())).thenReturn(Optional.of(existing));
        record.setReExaminationDate(null);

        service.syncFromMedicalRecord(record);

        assertThat(existing.getState()).isEqualTo(FollowUpState.CANCELLED);
        verify(reminderRepository).save(existing);
    }

    @Test
    @DisplayName("No date and no reminder: nothing is created")
    void sync_noDateNoReminder() {
        service.syncFromMedicalRecord(record);

        verify(reminderRepository, never()).save(any());
    }

    @Test
    @DisplayName("A date in the past creates no reminder")
    void sync_pastDate() {
        record.setReExaminationDate(TODAY.minusDays(1));

        service.syncFromMedicalRecord(record);

        verify(reminderRepository, never()).save(any());
    }

    @Test
    @DisplayName("A discharge with a re-examination date creates a reminder for the admission's patient")
    void sync_fromDischarge() {
        Department department = new Department();
        department.setDepartmentName("Ngoại");
        HospitalAdmission admission = new HospitalAdmission();
        admission.setPatientProfile(profile);
        admission.setDepartment(department);
        Discharge discharge = new Discharge();
        discharge.setDischargeId(UUID.randomUUID());
        discharge.setHospitalAdmission(admission);
        discharge.setReExaminationDate(TODAY.plusDays(30));

        service.syncFromDischarge(discharge);

        ArgumentCaptor<FollowUpReminder> saved = ArgumentCaptor.forClass(FollowUpReminder.class);
        verify(reminderRepository).save(saved.capture());
        assertThat(saved.getValue().getSourceType()).isEqualTo(FollowUpSource.DISCHARGE);
        assertThat(saved.getValue().getSourceId()).isEqualTo(discharge.getDischargeId());
        assertThat(saved.getValue().getDepartmentName()).isEqualTo("Ngoại");
    }

    // ---- sending ----

    @Test
    @DisplayName("A reminder due tomorrow is emailed and pushed, then marked SENT")
    void send_emailAndPush() {
        FollowUpReminder reminder = pending(TODAY.plusDays(1));
        reminder.setDoctorName("BS Tâm");
        when(reminderRepository.findByStateAndFollowUpDateBetween(FollowUpState.PENDING, TODAY, TODAY.plusDays(1)))
                .thenReturn(List.of(reminder));
        when(msGraphServices.sendHtmlEmail(eq("a@example.com"), anyString(), anyString())).thenReturn(true);
        when(pushSender.push(any(), anyString(), anyString(), anyMap())).thenReturn(1);

        int sent = service.sendDueReminders();

        assertThat(sent).isEqualTo(1);
        assertThat(reminder.getState()).isEqualTo(FollowUpState.SENT);
        assertThat(reminder.getSentAt()).isNotNull();
        verify(reminderRepository).save(reminder);
    }

    @Test
    @DisplayName("The email carries the date, the doctor and escapes text")
    void send_emailContent() {
        profile.setFullName("<b>A</b>");
        FollowUpReminder reminder = pending(TODAY.plusDays(1));
        reminder.setDoctorName("BS Tam");
        when(reminderRepository.findByStateAndFollowUpDateBetween(any(), any(), any())).thenReturn(List.of(reminder));
        when(msGraphServices.sendHtmlEmail(anyString(), anyString(), anyString())).thenReturn(true);

        service.sendDueReminders();

        ArgumentCaptor<String> html = ArgumentCaptor.forClass(String.class);
        verify(msGraphServices).sendHtmlEmail(anyString(), anyString(), html.capture());
        assertThat(html.getValue()).contains("BS Tam").contains("&lt;b&gt;").doesNotContain("<b>A</b>");
    }

    @Test
    @DisplayName("When the email fails and no device got a push, the reminder stays pending for the next run")
    void send_failureStaysPending() {
        FollowUpReminder reminder = pending(TODAY.plusDays(1));
        when(reminderRepository.findByStateAndFollowUpDateBetween(any(), any(), any())).thenReturn(List.of(reminder));
        when(msGraphServices.sendHtmlEmail(anyString(), anyString(), anyString())).thenReturn(false);

        assertThat(service.sendDueReminders()).isZero();
        assertThat(reminder.getState()).isEqualTo(FollowUpState.PENDING);
        verify(reminderRepository, never()).save(any());
    }

    @Test
    @DisplayName("A push alone is enough when the email fails")
    void send_pushOnlyIsEnough() {
        FollowUpReminder reminder = pending(TODAY.plusDays(1));
        when(reminderRepository.findByStateAndFollowUpDateBetween(any(), any(), any())).thenReturn(List.of(reminder));
        when(msGraphServices.sendHtmlEmail(anyString(), anyString(), anyString())).thenReturn(false);
        when(pushSender.push(any(), anyString(), anyString(), anyMap())).thenReturn(2);

        assertThat(service.sendDueReminders()).isEqualTo(1);
    }

    @Test
    @DisplayName("A patient with no email and no device cannot be reached, so the reminder is closed")
    void send_noContact() {
        profile.setEmail(null);
        FollowUpReminder reminder = pending(TODAY.plusDays(1));
        when(reminderRepository.findByStateAndFollowUpDateBetween(any(), any(), any())).thenReturn(List.of(reminder));

        service.sendDueReminders();

        assertThat(reminder.getState()).isEqualTo(FollowUpState.SENT);
        verify(msGraphServices, never()).sendHtmlEmail(any(), any(), any());
    }

    @Test
    @DisplayName("One failing reminder does not stop the others")
    void send_oneFailsOthersContinue() {
        PatientProfile other = new PatientProfile();
        other.setEmail("b@example.com");
        FollowUpReminder broken = pending(TODAY.plusDays(1));
        FollowUpReminder fine = pending(TODAY.plusDays(1));
        fine.setPatientProfile(other);
        when(reminderRepository.findByStateAndFollowUpDateBetween(any(), any(), any()))
                .thenReturn(List.of(broken, fine));
        when(msGraphServices.sendHtmlEmail(eq("a@example.com"), anyString(), anyString()))
                .thenThrow(new RuntimeException("graph down"));
        when(msGraphServices.sendHtmlEmail(eq("b@example.com"), anyString(), anyString())).thenReturn(true);

        assertThat(service.sendDueReminders()).isEqualTo(1);
        assertThat(broken.getState()).isEqualTo(FollowUpState.PENDING);
        assertThat(fine.getState()).isEqualTo(FollowUpState.SENT);
    }

    // ---- patient view ----

    @Test
    @DisplayName("A patient sees the upcoming reminders of all their profiles, not the cancelled ones")
    void myReminders() {
        Account account = new Account();
        when(accountServices.findAccountByToken("t")).thenReturn(account);
        FollowUpReminder reminder = pending(TODAY.plusDays(7));
        reminder.setSourceType(FollowUpSource.DISCHARGE);
        reminder.setDepartmentName("Ngoại");
        PatientProfile deleted = new PatientProfile();
        deleted.setDeleted(true);
        FollowUpReminder ofDeletedProfile = pending(TODAY.plusDays(8));
        ofDeletedProfile.setPatientProfile(deleted);
        when(reminderRepository
                .findByPatientProfile_AccountAndStateNotAndFollowUpDateGreaterThanEqualOrderByFollowUpDateAsc(
                        account, FollowUpState.CANCELLED, TODAY))
                .thenReturn(List.of(reminder, ofDeletedProfile));

        List<FollowUpReminderResponse> result = service.getMyReminders("t");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).followUpDate()).isEqualTo(TODAY.plusDays(7));
        assertThat(result.get(0).departmentName()).isEqualTo("Ngoại");
        assertThat(result.get(0).patientName()).isEqualTo("Nguyễn Văn A");
    }

    @Test
    @DisplayName("An invalid token is rejected")
    void myReminders_badToken() {
        when(accountServices.findAccountByToken("bad")).thenReturn(null);

        assertThatThrownBy(() -> service.getMyReminders("bad")).isInstanceOf(BadRequestException.class);
    }
}
