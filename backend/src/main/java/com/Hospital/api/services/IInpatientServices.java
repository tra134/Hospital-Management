package com.Hospital.api.services;

import com.Hospital.api.dto.request.doctor.AddMedicineRequest;
import com.Hospital.api.dto.request.doctor.CreateMedicalTestRequest;
import com.Hospital.api.dto.request.nurse.*;
import com.Hospital.api.dto.response.PaginationResponse;
import com.Hospital.api.dto.response.admin.PrescriptionItemResponse;
import com.Hospital.api.dto.response.admin.RoomResponse;
import com.Hospital.api.dto.response.doctor.DoctorMedicalTestResponse;
import com.Hospital.api.dto.response.nurse.*;
import com.Hospital.api.entity.*;

import com.Hospital.api.dto.response.MedicalServiceResponse;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface IInpatientServices {
    List<RoomResponse> getTreatmentRoomBySchedule(String inpatientNurseAuthorization);

    List<InpatientPatientResponse> getPatientsByRoom(int roomId,
                                                     String patientName);

    boolean createInpatientMedicalTest(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            CreateMedicalTestRequest request
    );

    PaginationResponse getInpatientMedicalTests(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            int serviceId,
            int page,
            int size
    );

    boolean deleteInpatientMedicalTest(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            UUID medicalTestId
    );

    List<MedicalServiceResponse> getAllMedicalTestServices();

    HospitalizationDetail updateDailyHospitalAdmissionDetails(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            UpdateDailyHospitalAdmissionDetailsRequest request
    );

    HospitalizationDetail getDailyHospitalAdmissionDetails(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            LocalDate date
    );

    List<DoctorDetailsRequest> getDoctorsInDepartment(
            String inpatientNurseAuthorization
    );

    HospitalAdmissionResponse getGeneralInfoOfHospitalAdmission(
            String inpatientNurseAuthorization,
            UUID hospitalizationId
    );

    List<TreatmentMedicine> getMedicinesOfHospitalAdmission(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            LocalDate date
    );

    List<TreatmentMedicine> createTreatmentMedicine(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            CreateTreatmentMedicineRequest request
    );

    List<TreatmentMedicineResponse> deleteTreatmentMedicine(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            UUID treatmentMedicineId,
            boolean deleteFromTomorrow
    );

    List<DoctorMedicalTestResponse> getInpatientMedicalTestsByDate(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            LocalDate date
    );

    HospitalizationDetailResponse convertHospitalizationDetailDTO(
            HospitalizationDetail hospitalizationDetail
    );

    HospitalAdmissionInvoiceRequest getInvoicesOfHospitalAdmission(
            String inpatientNurseAuthorization,
            UUID hospitalizationId
    );

    HospitalAdmissionInvoiceRequest getInvoicesOfHospitalAdmission(
            HospitalAdmission hospitalAdmission
    );

    DischargeDetailsResponse getDischargeDetails(
            String inpatientNurseAuthorization,
            UUID hospitalizationId
    );

    DischargeDetailsResponse updateDischargeDetails(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            UpdateDischargeDetailsRequest request
    );

    boolean confirmDischarge(
            String inpatientNurseAuthorization,
            UUID hospitalizationId
    );

    List<PrescriptionItemResponse> addDischargeMedicines(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            AddMedicineRequest request
    );

    List<PrescriptionItemResponse> getDischargeMedicines(
            String inpatientNurseAuthorization,
            UUID hospitalizationId
    );

    List<PrescriptionItemResponse> deleteDischargeMedicine(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            UUID prescriptionItemId
    );
}