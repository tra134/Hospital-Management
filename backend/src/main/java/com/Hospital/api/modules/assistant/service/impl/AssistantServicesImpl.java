package com.Hospital.api.modules.assistant.service.impl;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.integration.llm.LlmClient;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.assistant.dto.request.AskAssistantRequest;
import com.Hospital.api.modules.assistant.dto.response.AssistantAnswerResponse;
import com.Hospital.api.modules.assistant.service.IAssistantServices;
import com.Hospital.api.modules.assistant.service.impl.KnowledgeRetriever.Chunk;
import com.Hospital.api.modules.examination.dto.response.DoctorMedicalRecordResponse;
import com.Hospital.api.modules.examination.dto.response.PatientHistoryMedicalRecord;
import com.Hospital.api.modules.examination.dto.response.PatientHistoryRecordDetails;
import com.Hospital.api.modules.examination.service.IMedicalExamServices;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.service.IDepartmentServices;
import com.Hospital.api.modules.organization.service.IMedicalServiceServices;
import com.Hospital.api.modules.staff.entity.Doctor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;


@Service
public class AssistantServicesImpl implements IAssistantServices {
    private static final int MAX_RECORDS = 5;
    private static final int MAX_CHUNKS = 5;

    private static final String COMMON_RULES = """
            Bạn là trợ lý của bệnh viện. Trả lời bằng tiếng Việt, ngắn gọn, chỉ dựa trên thông tin trong phần \
            "Kiến thức" và "Dữ liệu cá nhân" bên dưới. Nếu thông tin không có trong đó, hãy nói bạn không biết. \
            Viết bằng văn bản thường, không dùng Markdown (không dùng **, #, hay bảng); nếu cần liệt kê thì mỗi ý \
            một dòng bắt đầu bằng "- ".
            """;
    private static final String PATIENT_RULES = """
            Người hỏi là bệnh nhân. Tuyệt đối không chẩn đoán bệnh, không kê đơn và không thay đổi liều thuốc. \
            Bạn được dùng thêm phần "Danh sách khoa". Chỉ gợi ý khoa có trong "Danh sách khoa"; nếu không khoa nào \
            thật sự phù hợp, hãy gợi ý khoa nội tổng quát trong danh sách (nếu có) để khám ban đầu. Sau đó hướng dẫn \
            ngắn cách đặt lịch theo "Kiến thức": chọn hồ sơ, chọn khoa, bác sĩ, khung giờ rồi thanh toán. Luôn khuyên \
            bệnh nhân đến gặp bác sĩ. Với triệu chứng khẩn cấp, hãy bảo bệnh nhân gọi 115 hoặc đến ngay cơ sở cấp cứu.
            """;
    private static final String DOCTOR_RULES = """
            Người hỏi là bác sĩ. Hãy tóm tắt và chỉ ra các thông tin liên quan trong hồ sơ. Mọi quyết định lâm sàng \
            do bác sĩ đưa ra.
            """;
    private static final String OTHER_RULES = """
            Chỉ trả lời các câu hỏi về quy trình của bệnh viện.
            """;
    private static final String IMAGE_RULES = """
            Người hỏi có gửi kèm ảnh. Riêng với nội dung ảnh, quy tắc "nói bạn không biết" ở trên không áp dụng: \
            hãy mô tả và giải thích chung những gì nhìn thấy, nhưng vẫn không chẩn đoán và nên khuyên đi khám khi cần. Không nhắc lại tên, \
            số điện thoại, địa chỉ, số giấy tờ, mã bệnh nhân hay bất kỳ thông tin định danh cá nhân nào nhìn thấy trong ảnh.
            """;

    private final IAccountServices accountServices;
    private final IDepartmentServices departmentServices;
    private final IMedicalServiceServices medicalServiceServices;
    private final IMedicalExamServices medicalExamServices;
    private final KnowledgeRetriever knowledgeRetriever;
    private final LlmClient llmClient;

    public AssistantServicesImpl(IAccountServices accountServices,
                                 IDepartmentServices departmentServices,
                                 IMedicalServiceServices medicalServiceServices,
                                 IMedicalExamServices medicalExamServices,
                                 KnowledgeRetriever knowledgeRetriever,
                                 LlmClient llmClient) {
        this.accountServices = accountServices;
        this.departmentServices = departmentServices;
        this.medicalServiceServices = medicalServiceServices;
        this.medicalExamServices = medicalExamServices;
        this.knowledgeRetriever = knowledgeRetriever;
        this.llmClient = llmClient;
    }

    @Override
    public AssistantAnswerResponse ask(String authorization, AskAssistantRequest request) {
        Account account = accountServices.findAccountByToken(authorization);
        boolean isDoctor = account.getStaff() instanceof Doctor;
        boolean isPatient = account.getStaff() == null;

        if (request.medicalExaminationId() != null && !isDoctor) {
            throw new BadRequestException("Chỉ bác sĩ mới được hỏi về ca khám");
        }

        List<String> sources = new ArrayList<>();
        StringBuilder personal = new StringBuilder();
        // Names masked by LlmClient wherever they appear in the outgoing text.
        Set<String> knownNames = new LinkedHashSet<>();
        knownNames.add(account.getFullName());
        if (isPatient) {
            addPatientContext(authorization, personal, sources, knownNames);
        } else if (isDoctor && request.medicalExaminationId() != null) {
            addDoctorContext(authorization, request, personal, sources, knownNames);
        }

        // Patients always get the full department list, so departments do not compete in retrieval for them.
        List<Department> departments = departmentServices.getAllActiveDepartments();
        StringBuilder departmentList = new StringBuilder();
        if (isPatient) {
            departments.forEach(d -> departmentList.append("- ").append(d.getDepartmentName())
                    .append(describe(d.getDescription())).append("\n"));
        }
        List<Chunk> chunks = knowledgeRetriever.search(request.question(),
                buildExtraChunks(isPatient ? List.of() : departments), MAX_CHUNKS);
        StringBuilder knowledge = new StringBuilder();
        for (Chunk chunk : chunks) {
            knowledge.append("[").append(chunk.source()).append("] ").append(chunk.text()).append("\n");
        }
        chunks.stream().map(Chunk::source).distinct().forEach(sources::add);

        String roleRules = isDoctor ? DOCTOR_RULES : isPatient ? PATIENT_RULES : OTHER_RULES;
        AskAssistantRequest.ImageAttachment image = request.image();
        String systemPrompt = COMMON_RULES + roleRules + (image == null ? "" : IMAGE_RULES)
                + "\n## Kiến thức\n" + knowledge
                + (isPatient ? "\n## Danh sách khoa\n" + (departmentList.isEmpty() ? "(không có)\n" : departmentList) : "")
                + "\n## Dữ liệu cá nhân\n" + (personal.isEmpty() ? "(không có)\n" : personal);

        List<LlmClient.Message> messages = new ArrayList<>();
        if (request.history() != null) {
            request.history().forEach(m -> messages.add(new LlmClient.Message(m.role(), m.content())));
        }
        messages.add(new LlmClient.Message("user", request.question(),
                image == null ? null : new LlmClient.Image(image.mimeType(), image.data())));

        // Patients do not see sources: record and knowledge ids only clutter their answer.
        return new AssistantAnswerResponse(llmClient.complete(systemPrompt, messages, knownNames),
                isPatient ? List.of() : sources);
    }

    private List<Chunk> buildExtraChunks(List<Department> departments) {
        Stream<Chunk> departmentChunks = departments.stream()
                .map(d -> new Chunk("khoa#" + d.getDepartmentName(),
                        "Khoa " + d.getDepartmentName() + describe(d.getDescription())));
        Stream<Chunk> services = medicalServiceServices.getAllActiveTests().stream()
                .map(s -> new Chunk("dich-vu#" + s.serviceName(),
                        "Dịch vụ " + s.serviceName() + describe(s.description())
                                + (s.price() > 0 ? ". Giá: " + (long) s.price() + " VND" : "")));
        return Stream.concat(departmentChunks, services).toList();
    }

    private static String describe(String description) {
        return description == null || description.isBlank() ? "" : ": " + description;
    }

    private void addPatientContext(String authorization, StringBuilder out, List<String> sources,
                                   Set<String> knownNames) {
        List<PatientHistoryMedicalRecord> profiles = medicalExamServices.patientGetMedicalRecords(authorization);
        profiles.forEach(profile -> knownNames.add(profile.profileName()));
        List<PatientHistoryMedicalRecord.Item> recent = profiles.stream()
                .flatMap(profile -> profile.items().stream())
                .filter(item -> item.date() != null)
                .sorted(Comparator.comparing(PatientHistoryMedicalRecord.Item::date).reversed())
                .limit(MAX_RECORDS)
                .toList();

        for (PatientHistoryMedicalRecord.Item item : recent) {
            PatientHistoryRecordDetails d = medicalExamServices
                    .patientGetMedicalRecordDetails(authorization, item.medicalRecordId());
            knownNames.add(d.doctorName());
            out.append("- Ngày khám: ").append(d.date())
                    .append("; Khoa: ").append(d.departmentName())
                    .append("; Triệu chứng: ").append(d.symptom())
                    .append("; Chẩn đoán: ").append(d.diagnosis());
            if (d.prescriptionItems() != null && !d.prescriptionItems().isEmpty()) {
                out.append("; Đơn thuốc: ");
                out.append(String.join(", ", d.prescriptionItems().stream()
                        .map(p -> p.medicineName() + " x" + p.quantity()
                                + (p.dosageInstruction() == null ? "" : " (" + p.dosageInstruction() + ")"))
                        .toList()));
            }
            if (d.reExaminationDate() != null) {
                out.append("; Ngày tái khám: ").append(d.reExaminationDate());
            }
            out.append("\n");
            sources.add("ho-so#" + d.date());
        }
    }

    private void addDoctorContext(String authorization, AskAssistantRequest request,
                                  StringBuilder out, List<String> sources, Set<String> knownNames) {
        DoctorMedicalRecordResponse r = medicalExamServices
                .doctorGetMedicalExamination(authorization, request.medicalExaminationId());
        if (r.patient() != null) {
            knownNames.add(r.patient().fullName());
        }
        out.append("Ca khám hiện tại: Triệu chứng: ").append(r.symptom())
                .append("; Chẩn đoán: ").append(r.diagnosis());
        if (r.dateOfReExamination() != null) {
            out.append("; Ngày tái khám: ").append(r.dateOfReExamination());
        }
        out.append("\n");
        if (r.history() != null) {
            r.history().stream().filter(Objects::nonNull).forEach(h ->
                    out.append("- Lần khám trước: ").append(h.date())
                            .append("; Khoa: ").append(h.departmentName()).append("\n"));
        }
        sources.add("ho-so#" + (r.createdAt() == null ? "ca-kham" : r.createdAt()));
    }
}
