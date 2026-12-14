package com.Hospital.api.modules.inpatient.service.impl;

import com.Hospital.api.integration.msgraph.IMSGraphServices;
import com.Hospital.api.modules.examination.entity.Icd10Code;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.inpatient.event.DischargeConfirmedEvent;
import com.Hospital.api.modules.inpatient.repository.HospitalAdmissionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.HtmlUtils;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Emails the discharge summary to the patient after the nurse confirms the discharge. Runs in the
 * background, so a missing email or a mail failure is only logged and never affects the discharge.
 * A failed send is tried again a few times, waiting longer each time.
 */
@Slf4j
@Component
public class DischargeEmailListener {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    // Wait before the 2nd and the 3rd attempt.
    private static final long[] BACKOFF_MILLIS = {2_000, 10_000};

    private final HospitalAdmissionRepository hospitalAdmissionRepository;
    private final IMSGraphServices msGraphServices;
    private final long[] backoffMillis;

    @Autowired
    public DischargeEmailListener(HospitalAdmissionRepository hospitalAdmissionRepository,
                                  IMSGraphServices msGraphServices) {
        this(hospitalAdmissionRepository, msGraphServices, BACKOFF_MILLIS);
    }

    public DischargeEmailListener(HospitalAdmissionRepository hospitalAdmissionRepository,
                           IMSGraphServices msGraphServices, long[] backoffMillis) {
        this.hospitalAdmissionRepository = hospitalAdmissionRepository;
        this.msGraphServices = msGraphServices;
        this.backoffMillis = backoffMillis;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void onDischargeConfirmed(DischargeConfirmedEvent event) {
        try {
            HospitalAdmission admission = hospitalAdmissionRepository.findById(event.hospitalAdmissionId()).orElse(null);
            Discharge discharge = admission == null ? null : admission.getDischarge();
            if (discharge == null) {
                log.warn("No discharge found for admission {}", event.hospitalAdmissionId());
                return;
            }
            PatientProfile profile = admission.getPatientProfile();
            if (profile == null || profile.getEmail() == null || profile.getEmail().isBlank()) {
                log.info("No email for the patient of admission {}", admission.getHospitalAdmissionCode());
                return;
            }
            String subject = "Tóm tắt ra viện " + admission.getHospitalAdmissionCode();
            String html = buildHtml(profile, admission, discharge);
            if (!sendWithRetry(profile.getEmail(), subject, html)) {
                log.error("Discharge email was not sent for admission {}", admission.getHospitalAdmissionCode());
            }
        } catch (Exception e) {
            log.error("Failed to send the discharge email for admission {}", event.hospitalAdmissionId(), e);
        }
    }

    // One try, then one more after each backoff. Both a false result and an exception count as a failure.
    private boolean sendWithRetry(String recipient, String subject, String html) {
        int attempts = backoffMillis.length + 1;
        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                if (msGraphServices.sendHtmlEmail(recipient, subject, html)) {
                    log.info("Discharge email sent on attempt {}", attempt);
                    return true;
                }
                log.warn("Discharge email attempt {} of {} failed", attempt, attempts);
            } catch (Exception e) {
                log.warn("Discharge email attempt {} of {} failed: {}", attempt, attempts, e.getMessage());
            }
            if (attempt < attempts && !pause(backoffMillis[attempt - 1])) {
                return false;
            }
        }
        return false;
    }

    private static boolean pause(long millis) {
        try {
            Thread.sleep(millis);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    static String buildHtml(PatientProfile profile, HospitalAdmission admission, Discharge discharge) {
        Icd10Code icd10 = admission.getIcd10();
        String diagnosis = text(admission.getDiagnosis());
        if (icd10 != null) {
            diagnosis += " (ICD-10 " + text(icd10.getCode()) + ": " + text(icd10.getNameVi()) + ")";
        }
        return "<p>Kính gửi " + text(profile.getFullName()) + ",</p>"
                + "<p>Bệnh viện gửi bạn tóm tắt đợt điều trị nội trú.</p>"
                + "<table>"
                + row("Mã nhập viện", text(admission.getHospitalAdmissionCode()))
                + row("Ngày nhập viện", date(admission.getAdmissionDate()))
                + row("Ngày ra viện", date(discharge.getDischargeDate()))
                + row("Chẩn đoán", diagnosis)
                + row("Tóm tắt ra viện", text(discharge.getDischargeSummary()))
                + row("Điều trị", text(discharge.getTreatments()))
                + row("Lời dặn", text(discharge.getNote()))
                + row("Ngày tái khám", date(discharge.getReExaminationDate()))
                + row("Tổng chi phí", money(admission.getTotalFee()))
                + row("Đã tạm ứng", money(admission.getPaidFee()))
                + row("Thanh toán khi ra viện", money(admission.getDischargeFee()))
                + "</table>";
    }

    private static String row(String label, String value) {
        return "<tr><td><b>" + label + "</b></td><td>" + value + "</td></tr>";
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? "Không có" : HtmlUtils.htmlEscape(value);
    }

    private static String date(LocalDate value) {
        return value == null ? "Không có" : value.format(DATE);
    }

    private static String money(BigDecimal value) {
        return value == null ? "Không có"
                : NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(value) + " đ";
    }
}
