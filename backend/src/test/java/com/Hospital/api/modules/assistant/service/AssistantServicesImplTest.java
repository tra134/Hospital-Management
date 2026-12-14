package com.Hospital.api.modules.assistant.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.integration.llm.LlmClient;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.assistant.dto.request.AskAssistantRequest;
import com.Hospital.api.modules.assistant.dto.response.AssistantAnswerResponse;
import com.Hospital.api.modules.assistant.service.impl.AssistantServicesImpl;
import com.Hospital.api.modules.assistant.service.impl.KnowledgeRetriever;
import com.Hospital.api.modules.examination.dto.request.HistoryMedicalRecordRequest;
import com.Hospital.api.modules.examination.dto.response.DoctorMedicalRecordResponse;
import com.Hospital.api.modules.examination.dto.response.MedicalRecordPatient;
import com.Hospital.api.modules.examination.dto.response.PatientHistoryMedicalRecord;
import com.Hospital.api.modules.examination.dto.response.PatientHistoryRecordDetails;
import com.Hospital.api.modules.examination.service.IMedicalExamServices;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.service.IDepartmentServices;
import com.Hospital.api.modules.organization.service.IMedicalServiceServices;
import com.Hospital.api.modules.patient.dto.response.PatientProfileItemResponse;
import com.Hospital.api.modules.pharmacy.dto.response.PrescriptionItemResponse;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.Nurse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssistantServicesImplTest {
    private static final String AUTH = "Bearer token";

    @Mock
    private IAccountServices accountServices;
    @Mock
    private IDepartmentServices departmentServices;
    @Mock
    private IMedicalServiceServices medicalServiceServices;
    @Mock
    private IMedicalExamServices medicalExamServices;
    @Mock
    private KnowledgeRetriever knowledgeRetriever;
    @Mock
    private LlmClient llmClient;

    private AssistantServicesImpl service;
    private Account account;

    @BeforeEach
    void setUp() {
        service = new AssistantServicesImpl(accountServices, departmentServices, medicalServiceServices,
                medicalExamServices, knowledgeRetriever, llmClient);
        account = mock(Account.class);
        org.mockito.Mockito.lenient().when(account.getFullName()).thenReturn("Account Holder");
        when(accountServices.findAccountByToken(AUTH)).thenReturn(account);
    }

    private void stubKnowledge() {
        when(departmentServices.getAllActiveDepartments()).thenReturn(List.of());
        when(medicalServiceServices.getAllActiveTests()).thenReturn(List.of());
        when(knowledgeRetriever.search(anyString(), anyList(), eq(5)))
                .thenReturn(List.of(new KnowledgeRetriever.Chunk("faq#dat-lich", "Cách đặt lịch khám")));
        when(llmClient.complete(anyString(), anyList(), anyCollection())).thenReturn("answer");
    }

    @SuppressWarnings("unchecked")
    private Collection<String> capturedNames() {
        ArgumentCaptor<Collection<String>> names = ArgumentCaptor.forClass(Collection.class);
        verify(llmClient).complete(anyString(), anyList(), names.capture());
        return names.getValue();
    }

    private String capturedPrompt() {
        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(llmClient).complete(prompt.capture(), anyList(), anyCollection());
        return prompt.getValue();
    }

    @Test
    @DisplayName("Patient prompt has own record content but no identifying data")
    void patientContext() {
        stubKnowledge();
        UUID recordId = UUID.randomUUID();
        when(account.getStaff()).thenReturn(null);
        when(medicalExamServices.patientGetMedicalRecords(AUTH)).thenReturn(List.of(
                new PatientHistoryMedicalRecord("Nguyen Van Secret", List.of(
                        new PatientHistoryMedicalRecord.Item(recordId, "Nội", "BS Lan", LocalDate.of(2026, 5, 1))))));
        var profile = new PatientProfileItemResponse(UUID.randomUUID(), "Nguyen Van Secret", null,
                "0901234567", "079123456789", null, null, null, null, null, null, null, "PC999", null);
        when(medicalExamServices.patientGetMedicalRecordDetails(AUTH, recordId)).thenReturn(
                new PatientHistoryRecordDetails(profile, "BK-SECRET", LocalDate.of(2026, 5, 1), "BS Lan", "Nội",
                        "ho", "viêm họng", null, null, null, List.of(new PrescriptionItemResponse(null, "Paracetamol", 10, "2 viên/ngày", 0)),
                        null));

        AssistantAnswerResponse response = service.ask(AUTH, new AskAssistantRequest("Tôi bị gì?", null, null, null));

        String prompt = capturedPrompt();
        assertThat(prompt).contains("viêm họng", "Paracetamol", "faq#dat-lich");
        assertThat(prompt).doesNotContain("Nguyen Van Secret", "0901234567", "BK-SECRET", "079123456789", "PC999");
        assertThat(prompt).doesNotContain("BS Lan", "Bác sĩ");
        assertThat(capturedNames()).contains("Account Holder", "Nguyen Van Secret", "BS Lan");
        assertThat(response.answer()).isEqualTo("answer");
        assertThat(response.sources()).isEmpty();
        verify(medicalExamServices, never()).doctorGetMedicalExamination(any(), any());
    }

    @Test
    @DisplayName("Doctor with examination id gets case context without patient data")
    void doctorContext() {
        stubKnowledge();
        UUID examId = UUID.randomUUID();
        Doctor doctor = mock(Doctor.class);
        when(account.getStaff()).thenReturn(doctor);
        var patient = new MedicalRecordPatient("Tran Thi Secret", null, null, null, null, null, null, null, null,
                "0911111111", "PC123");
        when(medicalExamServices.doctorGetMedicalExamination(AUTH, examId)).thenReturn(
                new DoctorMedicalRecordResponse(patient, Instant.parse("2026-05-01T00:00:00Z"), "sốt", "cúm",
                        null, null, null,
                        List.of(new HistoryMedicalRecordRequest(UUID.randomUUID(), LocalDate.of(2026, 1, 2), "Nội")),
                        null, null));

        AssistantAnswerResponse response = service.ask(AUTH, new AskAssistantRequest("Tóm tắt ca này", examId, null, null));

        assertThat(response.sources()).contains("faq#dat-lich");
        String prompt = capturedPrompt();
        assertThat(prompt).contains("không dùng Markdown");
        assertThat(prompt).contains("sốt", "cúm", "2026-01-02");
        assertThat(capturedNames()).contains("Tran Thi Secret");
        assertThat(prompt).doesNotContain("Tran Thi Secret", "0911111111", "PC123");
        verify(medicalExamServices, never()).patientGetMedicalRecords(any());
    }

    @Test
    @DisplayName("Non-doctor asking about an examination is rejected before calling the LLM")
    void nonDoctorWithExaminationId() {
        when(account.getStaff()).thenReturn(null);

        assertThatThrownBy(() -> service.ask(AUTH, new AskAssistantRequest("q", UUID.randomUUID(), null, null)))
                .isInstanceOf(BadRequestException.class);

        verify(llmClient, never()).complete(any(), any(), any());
    }

    @Test
    @DisplayName("Other staff roles get no personal context")
    void otherRole() {
        stubKnowledge();
        Nurse nurse = mock(Nurse.class);
        when(account.getStaff()).thenReturn(nurse);

        service.ask(AUTH, new AskAssistantRequest("Quy trình?", null, null, null));

        verify(medicalExamServices, never()).patientGetMedicalRecords(any());
        verify(medicalExamServices, never()).doctorGetMedicalExamination(any(), any());
        assertThat(capturedPrompt()).contains("(không có)");
    }

    @Test
    @DisplayName("History is sent first and the question last")
    void historyOrder() {
        stubKnowledge();
        Nurse nurse = mock(Nurse.class);
        when(account.getStaff()).thenReturn(nurse);
        var history = List.of(new AskAssistantRequest.HistoryMessage("user", "hỏi 1"),
                new AskAssistantRequest.HistoryMessage("assistant", "đáp 1"));

        AskAssistantRequest request = new AskAssistantRequest("hỏi 2", null, history, null);
        service.ask(AUTH, request);

        ArgumentCaptor<List<LlmClient.Message>> messages = ArgumentCaptor.forClass(List.class);
        verify(llmClient).complete(anyString(), messages.capture(), anyCollection());
        assertThat(messages.getValue()).containsExactly(
                new LlmClient.Message("user", "hỏi 1"),
                new LlmClient.Message("assistant", "đáp 1"),
                new LlmClient.Message("user", "hỏi 2"));
        assertThat(request.history()).isEqualTo(history);
    }

    @Test
    @DisplayName("Image is attached only to the current question and adds the no-identifier rule")
    void imageGoesWithCurrentQuestion() {
        stubKnowledge();
        when(account.getStaff()).thenReturn(mock(Nurse.class));
        var history = List.of(new AskAssistantRequest.HistoryMessage("user", "hỏi 1"));

        service.ask(AUTH, new AskAssistantRequest("Ảnh này là gì?", null, history,
                new AskAssistantRequest.ImageAttachment("image/png", "aGVsbG8=")));

        ArgumentCaptor<List<LlmClient.Message>> messages = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(llmClient).complete(prompt.capture(), messages.capture(), anyCollection());
        assertThat(messages.getValue()).containsExactly(
                new LlmClient.Message("user", "hỏi 1"),
                new LlmClient.Message("user", "Ảnh này là gì?", new LlmClient.Image("image/png", "aGVsbG8=")));
        assertThat(prompt.getValue()).contains("thông tin định danh cá nhân nào nhìn thấy trong ảnh");
    }

    private static Department department(String name, String description) {
        Department department = new Department();
        department.setDepartmentName(name);
        department.setDescription(description);
        return department;
    }

    @Test
    @DisplayName("Patient prompt lists every active department and keeps them out of retrieval")
    void patientGetsDepartmentList() {
        stubKnowledge();
        when(departmentServices.getAllActiveDepartments()).thenReturn(List.of(
                department("Nội tổng quát", "Khám ban đầu"), department("Chấn thương chỉnh hình", null)));
        when(account.getStaff()).thenReturn(null);
        when(medicalExamServices.patientGetMedicalRecords(AUTH)).thenReturn(List.of());

        AssistantAnswerResponse response = service.ask(AUTH,
                new AskAssistantRequest("Tôi bị đau chân do chơi thể thao, nên đi khám thế nào?", null, null, null));

        assertThat(capturedPrompt()).contains("## Danh sách khoa",
                "- Nội tổng quát: Khám ban đầu", "- Chấn thương chỉnh hình\n");
        ArgumentCaptor<List<KnowledgeRetriever.Chunk>> extra = ArgumentCaptor.forClass(List.class);
        verify(knowledgeRetriever).search(anyString(), extra.capture(), eq(5));
        assertThat(extra.getValue()).isEmpty();
        assertThat(response.sources()).isEmpty();
    }

    @Test
    @DisplayName("Doctor prompt has no department list section")
    void doctorHasNoDepartmentList() {
        stubKnowledge();
        when(departmentServices.getAllActiveDepartments()).thenReturn(List.of(department("Nội tổng quát", null)));
        when(account.getStaff()).thenReturn(mock(Doctor.class));

        service.ask(AUTH, new AskAssistantRequest("Khoa nào khám ban đầu?", null, null, null));

        assertThat(capturedPrompt()).doesNotContain("## Danh sách khoa");
        ArgumentCaptor<List<KnowledgeRetriever.Chunk>> extra = ArgumentCaptor.forClass(List.class);
        verify(knowledgeRetriever).search(anyString(), extra.capture(), eq(5));
        assertThat(extra.getValue()).extracting(KnowledgeRetriever.Chunk::source).containsExactly("khoa#Nội tổng quát");
    }
}
