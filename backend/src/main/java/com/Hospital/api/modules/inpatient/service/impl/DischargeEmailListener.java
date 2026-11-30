package com.Hospital.api.modules.inpatient.service.impl;

import com.Hospital.api.integration.msgraph.IMSGraphServices;
import com.Hospital.api.modules.examination.entity.Icd10Code;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.event.DischargePaidEvent;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import lombok.extern.slf4j.Slf4j;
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
 * Emails the discharge summary to the patient after a discharge payment commits. Runs in the
 * background, so a missing email or a mail failure is only logged and never affects the payment.
 */
@Slf4j
@Component
public class DischargeEmailListener {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final TransactionRepository transactionRepository;
    private final IMSGraphServices msGraphServices;

    public DischargeEmailListener(TransactionRepository transactionRepository, IMSGraphServices msGraphServices) {
        this.transactionRepository = transactionRepository;
        this.msGraphServices = msGraphServices;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void onDischargePaid(DischargePaidEvent event) {
        try {
            Transaction transaction = transactionRepository.findById(event.transactionId()).orElse(null);
            Discharge discharge = transaction == null ? null : transaction.getDischarge();
            if (discharge == null || discharge.getHospitalAdmission() == null) {
                log.warn("No discharge found for transaction {}", event.transactionId());
                return;
            }
            HospitalAdmission admission = discharge.getHospitalAdmission();
            PatientProfile profile = admission.getPatientProfile();
            if (profile == null || profile.getEmail() == null || profile.getEmail().isBlank()) {
                log.info("No email for the patient of admission {}", admission.getHospitalAdmissionCode());
                return;
            }
            boolean sent = msGraphServices.sendHtmlEmail(profile.getEmail(),
                    "Tóm tắt ra viện " + admission.getHospitalAdmissionCode(),
                    buildHtml(profile, admission, discharge));
            if (!sent) {
                log.error("Discharge email was not sent for admission {}", admission.getHospitalAdmissionCode());
            }
        } catch (Exception e) {
            log.error("Failed to send the discharge email for transaction {}", event.transactionId(), e);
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
