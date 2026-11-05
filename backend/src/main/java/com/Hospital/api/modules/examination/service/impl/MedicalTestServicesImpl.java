package com.Hospital.api.modules.examination.service.impl;

import com.Hospital.api.modules.examination.dto.response.MedicalTestResultResponse;
import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.examination.dto.response.PatientMedicalTestDetailsResponse;
import com.Hospital.api.modules.payment.dto.response.PaymentResponse;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import java.time.LocalDate;
import com.Hospital.api.modules.examination.constant.MedicalTestState;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.payment.dto.request.PayMedicalTestRequest;
import com.Hospital.api.modules.examination.dto.request.CompleteMedicalTestRequest;
import com.Hospital.api.modules.examination.dto.request.CreateMedicalTestRequest;
import com.Hospital.api.modules.organization.dto.response.LabRoomResponse;
import com.Hospital.api.modules.examination.dto.response.MedicalTestRecordResponse;
import com.Hospital.api.modules.examination.service.IMedicalTestServices;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.*;

@Service
public class MedicalTestServicesImpl implements IMedicalTestServices {

    @Override
    public MedicalTest acceptMedicalTest(String authorization, UUID medicalTestId) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public MedicalTestRecordResponse getMedicalTestRecordById(UUID medicalTestId) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public boolean completeMedicalTest(UUID medicalTestId, CompleteMedicalTestRequest request) throws IOException {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public PatientMedicalTestDetailsResponse patientGetMedicalTestDetails(String medicalTestCode) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public PaymentResponse patientPayMedicalTest(PayMedicalTestRequest request, String origin) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public List<MedicalService> patientGetMedicalTests() {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public List<MedicalTestResultResponse> patientGetMedicalTestResults(
            String patientCode, LocalDate fromDate, LocalDate toDate, String sort, int serviceId) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public List<LabRoomResponse> getLabRooms(RoomType roomType) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public PaginationResponse getMedicalTestsByRoomId(
            Integer roomId, String search, MedicalTestState state, int page, int size) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public Map<String, String> getNextQueueNumber(Integer roomId) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public Map<String, String> getRoomCounter(Integer roomId) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public MedicalTest createMedicalTest(
            CreateMedicalTestRequest request,
            MedicalExaminationRecord examinationRecord,
            HospitalAdmission hospitalAdmission) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public Page<MedicalTest> getMedicalTestsByHospitalAdmission(
            HospitalAdmission hospitalAdmission, int serviceId, int page, int size) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public void deleteHospitalAdmissionMedicalTest(HospitalAdmission hospitalAdmission, UUID medicalTestId) {
        throw new UnsupportedOperationException("TODO: implement");
    }

    @Override
    public List<MedicalTest> getMedicalTestsByHospitalAdmissionAndDate(
            HospitalAdmission hospitalAdmission, LocalDate date) {
        throw new UnsupportedOperationException("TODO: implement");
    }
}
