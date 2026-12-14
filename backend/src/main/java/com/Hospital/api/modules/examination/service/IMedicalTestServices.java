package com.Hospital.api.modules.examination.service;

import com.Hospital.api.modules.examination.dto.response.MedicalTestResultResponse;
import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.examination.dto.response.PatientMedicalTestDetailsResponse;
import com.Hospital.api.modules.payment.dto.response.PaymentResponse;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.organization.dto.response.MedicalServiceResponse;
import com.Hospital.api.modules.examination.dto.response.SearchMedicalTestResponse;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import java.time.LocalDate;
import com.Hospital.api.modules.examination.constant.MedicalTestState;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.payment.dto.request.PayMedicalTestRequest;
import com.Hospital.api.modules.examination.dto.request.CompleteMedicalTestRequest;
import com.Hospital.api.modules.examination.dto.request.CreateMedicalTestRequest;
import com.Hospital.api.modules.organization.dto.response.LabRoomResponse;
import com.Hospital.api.modules.examination.dto.response.MedicalTestRecordResponse;
import org.springframework.data.domain.Page;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface IMedicalTestServices {
    MedicalTest acceptMedicalTest(String authorization,
                                  UUID medicalTestId);

    MedicalTestRecordResponse getMedicalTestRecordById(UUID medicalTestId);

    boolean completeMedicalTest(String authorization,
                                UUID medicalTestId,
                                CompleteMedicalTestRequest request) throws IOException;

    PatientMedicalTestDetailsResponse patientGetMedicalTestDetails(String authorization, String medicalTestCode);

    PaymentResponse patientPayMedicalTest(String authorization,
                                          PayMedicalTestRequest request,
                                          String origin);

    List<MedicalServiceResponse> patientGetMedicalTests(int page, int limit);

    List<MedicalTestResultResponse> patientGetMedicalTestResults(
            String authorization,
            String patientCode,
            LocalDate fromDate,
            LocalDate toDate,
            String sort,
            int serviceId
    );

    List<LabRoomResponse> getLabRooms(RoomType roomType);

    PaginationResponse<SearchMedicalTestResponse> getMedicalTestsByRoomId(
            Integer roomId,
            String search,
            MedicalTestState state,
            int page,
            int size
    );

    Map<String, String> getNextQueueNumber(Integer roomId);

    Map<String, String> getRoomCounter(Integer roomId);

    MedicalTest createMedicalTest(
            CreateMedicalTestRequest request,
            MedicalExaminationRecord examinationRecord,
            HospitalAdmission hospitalAdmission
    );

    Page<MedicalTest> getMedicalTestsByHospitalAdmission(
            HospitalAdmission hospitalAdmission,
            int serviceId,
            int page,
            int size
    );

    void deleteHospitalAdmissionMedicalTest(
            HospitalAdmission hospitalAdmission,
            UUID medicalTestId
    );

    List<MedicalTest> getMedicalTestsByHospitalAdmissionAndDate(
            HospitalAdmission hospitalAdmission,
            LocalDate date
    );
}