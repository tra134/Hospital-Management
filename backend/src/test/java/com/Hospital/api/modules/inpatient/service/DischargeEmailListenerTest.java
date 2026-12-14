package com.Hospital.api.modules.inpatient.service;

import com.Hospital.api.integration.msgraph.IMSGraphServices;
import com.Hospital.api.modules.examination.entity.Icd10Code;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.service.impl.DischargeEmailListener;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.inpatient.event.DischargeConfirmedEvent;
import com.Hospital.api.modules.inpatient.repository.HospitalAdmissionRepository;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DischargeEmailListenerTest {

    @Mock
    private HospitalAdmissionRepository hospitalAdmissionRepository;
    @Mock
    private IMSGraphServices msGraphServices;

    private DischargeEmailListener listener;
    private UUID admissionId;
    private PatientProfile profile;
    private Discharge discharge;

    @BeforeEach
    void setUp() {
        // No real waiting between attempts in tests.
        listener = new DischargeEmailListener(hospitalAdmissionRepository, msGraphServices, new long[]{0, 0});
        admissionId = UUID.randomUUID();

        profile = new PatientProfile();
        profile.setFullName("Nguyễn Văn A");
        profile.setEmail("patient@example.com");

        HospitalAdmission admission = new HospitalAdmission();
        admission.setHospitalAdmissionId(admissionId);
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

        admission.setDischarge(discharge);
        when(hospitalAdmissionRepository.findById(admissionId)).thenReturn(Optional.of(admission));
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

        listener.onDischargeConfirmed(new DischargeConfirmedEvent(admissionId));

        ArgumentCaptor<String> subject = ArgumentCaptor.forClass(String.class);
        verify(msGraphServices).sendHtmlEmail(eq("patient@example.com"), subject.capture(), anyString());
        assertThat(subject.getValue()).contains("HA123");
        assertThat(sentHtml()).contains("HA123", "1.500.000 đ", "ICD-10 J18.9");
    }

    @Test
    @DisplayName("Text entered by staff is HTML-escaped")
    void escapesHtml() {
        discharge.setDischargeSummary("<script>alert(1)</script>");
        when(msGraphServices.sendHtmlEmail(anyString(), anyString(), anyString())).thenReturn(true);

        listener.onDischargeConfirmed(new DischargeConfirmedEvent(admissionId));

        assertThat(sentHtml()).contains("&lt;script&gt;").doesNotContain("<script>");
    }

    @Test
    @DisplayName("No email is sent when the profile has no email")
    void noEmail() {
        profile.setEmail(" ");

        listener.onDischargeConfirmed(new DischargeConfirmedEvent(admissionId));

        verify(msGraphServices, never()).sendHtmlEmail(any(), any(), any());
    }

    @Test
    @DisplayName("An unknown admission sends nothing and does not throw")
    void unknownAdmission() {
        when(hospitalAdmissionRepository.findById(admissionId)).thenReturn(Optional.empty());

        assertThatCode(() -> listener.onDischargeConfirmed(new DischargeConfirmedEvent(admissionId)))
                .doesNotThrowAnyException();
        verify(msGraphServices, never()).sendHtmlEmail(any(), any(), any());
    }

    @Test
    @DisplayName("A mail failure is logged and never thrown; every attempt is made")
    void mailFailure() {
        when(msGraphServices.sendHtmlEmail(anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("smtp down"));

        assertThatCode(() -> listener.onDischargeConfirmed(new DischargeConfirmedEvent(admissionId)))
                .doesNotThrowAnyException();
        verify(msGraphServices, times(3)).sendHtmlEmail(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("A failed send is retried and stops after the first success")
    void retriesUntilSent() {
        when(msGraphServices.sendHtmlEmail(anyString(), anyString(), anyString()))
                .thenReturn(false)
                .thenThrow(new RuntimeException("timeout"))
                .thenReturn(true);

        listener.onDischargeConfirmed(new DischargeConfirmedEvent(admissionId));

        verify(msGraphServices, times(3)).sendHtmlEmail(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("A first success sends only one email")
    void noRetryAfterSuccess() {
        when(msGraphServices.sendHtmlEmail(anyString(), anyString(), anyString())).thenReturn(true);

        listener.onDischargeConfirmed(new DischargeConfirmedEvent(admissionId));

        verify(msGraphServices, times(1)).sendHtmlEmail(anyString(), anyString(), anyString());
    }
}
