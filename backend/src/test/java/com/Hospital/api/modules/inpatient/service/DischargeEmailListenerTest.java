package com.Hospital.api.modules.inpatient.service;

import com.Hospital.api.integration.msgraph.IMSGraphServices;
import com.Hospital.api.modules.examination.entity.Icd10Code;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.service.impl.DischargeEmailListener;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.event.DischargePaidEvent;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DischargeEmailListenerTest {

    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private IMSGraphServices msGraphServices;

    private DischargeEmailListener listener;
    private UUID transactionId;
    private PatientProfile profile;
    private Discharge discharge;

    @BeforeEach
    void setUp() {
        listener = new DischargeEmailListener(transactionRepository, msGraphServices);
        transactionId = UUID.randomUUID();

        profile = new PatientProfile();
        profile.setFullName("Nguyễn Văn A");
        profile.setEmail("patient@example.com");

        HospitalAdmission admission = new HospitalAdmission();
        admission.setHospitalAdmissionCode("HA123");
        admission.setPatientProfile(profile);
        admission.setAdmissionDate(LocalDate.of(2026, 11, 20));
        admission.setDiagnosis("Viêm phổi");
        admission.setIcd10(new Icd10Code("J18.9", "Viêm phổi, không xác định", "Bệnh hệ hô hấp",
                "viem phoi, khong xac dinh"));
        admission.setTotalFee(new BigDecimal("1500000"));
        admission.setPaidFee(new BigDecimal("1000000"));
        admission.setDischargeFee(new BigDecimal("500000"));

        discharge = new Discharge();
        discharge.setHospitalAdmission(admission);
        discharge.setDischargeDate(LocalDate.of(2026, 11, 30));
        discharge.setDischargeSummary("Ổn định");

        Transaction transaction = new Transaction();
        transaction.setTransactionId(transactionId);
        transaction.setDischarge(discharge);
        when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(transaction));
    }

    private String sentHtml() {
        ArgumentCaptor<String> html = ArgumentCaptor.forClass(String.class);
        verify(msGraphServices).sendHtmlEmail(eq("patient@example.com"), anyString(), html.capture());
        return html.getValue();
    }

    @Test
    @DisplayName("The summary is emailed to the profile email with the admission code, fees and ICD-10 code")
    void sendsSummary() {
        when(msGraphServices.sendHtmlEmail(anyString(), anyString(), anyString())).thenReturn(true);

        listener.onDischargePaid(new DischargePaidEvent(transactionId));

        ArgumentCaptor<String> subject = ArgumentCaptor.forClass(String.class);
        verify(msGraphServices).sendHtmlEmail(eq("patient@example.com"), subject.capture(), anyString());
        assertThat(subject.getValue()).contains("HA123");
        assertThat(sentHtml()).contains("HA123", "1.500.000 đ", "ICD-10 J18.9");
    }

    @Test
    @DisplayName("Text entered by staff is HTML-escaped")
    void escapesHtml() {
        discharge.setDischargeSummary("<script>alert(1)</script>");

        listener.onDischargePaid(new DischargePaidEvent(transactionId));

        assertThat(sentHtml()).contains("&lt;script&gt;").doesNotContain("<script>");
    }

    @Test
    @DisplayName("No email is sent when the profile has no email")
    void noEmail() {
        profile.setEmail(" ");

        listener.onDischargePaid(new DischargePaidEvent(transactionId));

        verify(msGraphServices, never()).sendHtmlEmail(any(), any(), any());
    }

    @Test
    @DisplayName("An unknown transaction sends nothing and does not throw")
    void unknownTransaction() {
        when(transactionRepository.findById(transactionId)).thenReturn(Optional.empty());

        assertThatCode(() -> listener.onDischargePaid(new DischargePaidEvent(transactionId)))
                .doesNotThrowAnyException();
        verify(msGraphServices, never()).sendHtmlEmail(any(), any(), any());
    }

    @Test
    @DisplayName("A mail failure is logged and never thrown")
    void mailFailure() {
        when(msGraphServices.sendHtmlEmail(anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("smtp down"));

        assertThatCode(() -> listener.onDischargePaid(new DischargePaidEvent(transactionId)))
                .doesNotThrowAnyException();
    }
}
