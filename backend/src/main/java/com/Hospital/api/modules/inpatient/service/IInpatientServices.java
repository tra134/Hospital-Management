package com.Hospital.api.modules.inpatient.service;

import com.Hospital.api.modules.inpatient.dto.request.CreateTreatmentMedicineRequest;
import com.Hospital.api.modules.staff.dto.request.DoctorDetailsRequest;
import com.Hospital.api.modules.inpatient.dto.request.HospitalAdmissionInvoiceRequest;
import com.Hospital.api.modules.inpatient.dto.request.UpdateDailyHospitalAdmissionDetailsRequest;
import com.Hospital.api.modules.inpatient.dto.request.UpdateDischargeDetailsRequest;
import com.Hospital.api.modules.inpatient.dto.response.DischargeDetailsResponse;
import com.Hospital.api.modules.inpatient.dto.response.HospitalAdmissionResponse;
import com.Hospital.api.modules.inpatient.dto.response.HospitalizationDetailResponse;
import com.Hospital.api.modules.inpatient.dto.response.InpatientPatientResponse;
import com.Hospital.api.modules.inpatient.dto.response.TreatmentMedicineResponse;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.entity.HospitalizationDetail;
import com.Hospital.api.modules.inpatient.entity.TreatmentMedicine;
import com.Hospital.api.modules.pharmacy.dto.request.AddMedicineRequest;
import com.Hospital.api.modules.examination.dto.request.CreateMedicalTestRequest;
import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.pharmacy.dto.response.PrescriptionItemResponse;
import com.Hospital.api.modules.organization.dto.response.RoomResponse;
import com.Hospital.api.modules.examination.dto.response.DoctorMedicalTestResponse;
import com.Hospital.api.modules.organization.dto.response.MedicalServiceResponse;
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

    List<TreatmentMedicineResponse> getMedicinesOfHospitalAdmission(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            LocalDate date
    );

    List<TreatmentMedicineResponse> createTreatmentMedicine(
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