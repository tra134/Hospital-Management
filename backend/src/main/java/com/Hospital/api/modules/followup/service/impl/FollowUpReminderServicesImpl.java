package com.Hospital.api.modules.followup.service.impl;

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
import com.Hospital.api.modules.followup.service.IFollowUpReminderServices;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.staff.entity.Doctor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Follow-up reminders. They never book a visit or hold a slot; the patient is only told, by email
 * and by push, the day before.
 */
@Slf4j
@Service
public class FollowUpReminderServicesImpl implements IFollowUpReminderServices {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final FollowUpReminderRepository reminderRepository;
    private final IAccountServices accountServices;
    private final IMSGraphServices msGraphServices;
    private final AccountPushSender pushSender;

    public FollowUpReminderServicesImpl(
            FollowUpReminderRepository reminderRepository,
            IAccountServices accountServices,
            IMSGraphServices msGraphServices,
            AccountPushSender pushSender
    ) {
        this.reminderRepository = reminderRepository;
        this.accountServices = accountServices;
        this.msGraphServices = msGraphServices;
        this.pushSender = pushSender;
    }

    @Override
    @Transactional
    public void syncFromMedicalRecord(MedicalExaminationRecord record) {
        DoctorSchedule schedule = record.getDoctorSchedule();
        Doctor doctor = schedule == null ? null : schedule.getDoctor();
        Department department = schedule != null && schedule.getMedicalService() != null
                ? schedule.getMedicalService().getDepartment()
                : doctor == null ? null : doctor.getDepartment();
        sync(FollowUpSource.MEDICAL_EXAMINATION, record.getMedicalExaminationRecordId(),
                record.getReExaminationDate(), record.getPatientProfile(),
                department == null ? null : department.getDepartmentName(),
                doctor == null ? null : doctor.getFullName());
    }

    @Override
    @Transactional
    public void syncFromDischarge(Discharge discharge) {
        HospitalAdmission admission = discharge.getHospitalAdmission();
        if (admission == null) {
            return;
        }
        Department department = admission.getDepartment();
        Doctor doctor = discharge.getDoctor() != null ? discharge.getDoctor() : admission.getDoctor();
        sync(FollowUpSource.DISCHARGE, discharge.getDischargeId(), discharge.getReExaminationDate(),
                admission.getPatientProfile(),
                department == null ? null : department.getDepartmentName(),
                doctor == null ? null : doctor.getFullName());
    }

    private void sync(FollowUpSource source, UUID sourceId, LocalDate date, PatientProfile profile,
                      String departmentName, String doctorName) {
        if (sourceId == null || profile == null) {
            return;
        }
        FollowUpReminder existing = reminderRepository.findBySourceTypeAndSourceId(source, sourceId).orElse(null);

        if (date == null || date.isBefore(LocalDate.now(DateCommon.ZONE))) {
            // The date was removed: stop reminding about it.
            if (existing != null && existing.getState() == FollowUpState.PENDING) {
                existing.setState(FollowUpState.CANCELLED);
                reminderRepository.save(existing);
            }
            return;
        }

        if (existing == null) {
            existing = new FollowUpReminder();
            existing.setSourceType(source);
            existing.setSourceId(sourceId);
            existing.setPatientProfile(profile);
        } else if (date.equals(existing.getFollowUpDate()) && existing.getState() != FollowUpState.CANCELLED) {
            return;
        }
        existing.setFollowUpDate(date);
        existing.setDepartmentName(departmentName);
        existing.setDoctorName(doctorName);
        existing.setState(FollowUpState.PENDING);
        existing.setSentAt(null);
        reminderRepository.save(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FollowUpReminderResponse> getMyReminders(String authorization) {
        Account account = accountServices.findAccountByToken(authorization);
        if (account == null) {
            throw new BadRequestException("Invalid token", 401);
        }
        return reminderRepository
                .findByPatientProfile_AccountAndStateNotAndFollowUpDateGreaterThanEqualOrderByFollowUpDateAsc(
                        account, FollowUpState.CANCELLED, LocalDate.now(DateCommon.ZONE))
                .stream()
                .filter(reminder -> !reminder.getPatientProfile().isDeleted())
                .map(FollowUpReminderResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public int sendDueReminders() {
        LocalDate today = LocalDate.now(DateCommon.ZONE);
        List<FollowUpReminder> due = reminderRepository.findByStateAndFollowUpDateBetween(
                FollowUpState.PENDING, today, today.plusDays(1));

        int reminded = 0;
        for (FollowUpReminder reminder : due) {
            try {
                if (remind(reminder)) {
                    reminder.setState(FollowUpState.SENT);
                    reminder.setSentAt(Instant.now());
                    reminderRepository.save(reminder);
                    reminded++;
                }
            } catch (Exception e) {
                // Left PENDING: the next run tries again while the visit is still today or tomorrow.
                log.error("Follow-up reminder {} failed", reminder.getFollowUpReminderId(), e);
            }
        }
        return reminded;
    }

    /** @return false when the reminder should be tried again later */
    private boolean remind(FollowUpReminder reminder) {
        PatientProfile profile = reminder.getPatientProfile();
        if (profile == null || profile.isDeleted()) {
            return true;
        }
        String date = reminder.getFollowUpDate().format(DATE);
        boolean hasEmail = profile.getEmail() != null && !profile.getEmail().isBlank();

        int pushed = pushSender.push(profile.getAccount(), "Nhắc lịch tái khám",
                "Bạn có lịch tái khám ngày " + date, Map.of(
                        "type", "FOLLOW_UP_REMINDER",
                        "followUpReminderId", String.valueOf(reminder.getFollowUpReminderId()),
                        "date", reminder.getFollowUpDate().toString()));

        boolean emailed = false;
        if (hasEmail) {
            emailed = msGraphServices.sendHtmlEmail(profile.getEmail(), "Nhắc lịch tái khám ngày " + date,
                    buildHtml(profile, reminder, date));
            if (!emailed) {
                log.error("Follow-up email was not sent for reminder {}", reminder.getFollowUpReminderId());
            }
        }

        if (emailed || pushed > 0) {
            return true;
        }
        if (hasEmail) {
            return false;
        }
        log.info("No email or device for the patient of follow-up reminder {}", reminder.getFollowUpReminderId());
        return true;
    }

    static String buildHtml(PatientProfile profile, FollowUpReminder reminder, String date) {
        return "<p>Kính gửi " + text(profile.getFullName()) + ",</p>"
                + "<p>Bệnh viện nhắc bạn có lịch tái khám vào ngày <b>" + date + "</b>.</p>"
                + "<table>"
                + row("Khoa", text(reminder.getDepartmentName()))
                + row("Bác sĩ", text(reminder.getDoctorName()))
                + "</table>"
                + "<p>Vui lòng đặt lịch khám trên ứng dụng nếu bạn chưa có lịch.</p>";
    }

    private static String row(String label, String value) {
        return "<tr><td><b>" + label + "</b></td><td>" + value + "</td></tr>";
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? "Không có" : HtmlUtils.htmlEscape(value);
    }
}
