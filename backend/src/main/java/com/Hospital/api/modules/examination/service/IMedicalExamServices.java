package com.Hospital.api.modules.examination.service;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.booking.dto.request.NurseCreateBookingRequest;
import com.Hospital.api.modules.examination.dto.request.CreateMedicalTestRequest;
import com.Hospital.api.modules.examination.dto.request.NonPatientMedicalExamRequest;
import com.Hospital.api.modules.examination.dto.request.PatientMedicalExamRequest;
import com.Hospital.api.modules.examination.dto.request.UpdateMedicalRecordRequest;
import com.Hospital.api.modules.examination.dto.response.DoctorMedicalRecordResponse;
import com.Hospital.api.modules.examination.dto.response.DoctorMedicalTestResponse;
import com.Hospital.api.modules.examination.dto.response.HistoryMedicalRecordResponse;
import com.Hospital.api.modules.examination.dto.response.MedicalExaminationRecordItemResponse;
import com.Hospital.api.modules.examination.dto.response.MedicalRecordItemResponse;
import com.Hospital.api.modules.examination.dto.response.MedicalRecordResponse;
import com.Hospital.api.modules.examination.dto.response.PatientHistoryMedicalRecord;
import com.Hospital.api.modules.examination.dto.response.PatientHistoryRecordDetails;
import com.Hospital.api.modules.inpatient.dto.request.HospitalAdmissionRequest;
import com.Hospital.api.modules.inpatient.dto.response.HospitalAdmissionResponse;
import com.Hospital.api.modules.pharmacy.dto.request.AddMedicineRequest;
import com.Hospital.api.modules.pharmacy.dto.response.PrescriptionItemResponse;

import java.util.List;
import java.util.UUID;

public interface IMedicalExamServices {
    MedicalExaminationRecordItemResponse createNonPatientMedicalExamRecord(NonPatientMedicalExamRequest request);

    MedicalExaminationRecordItemResponse createPatientMedicalExamRecord(PatientMedicalExamRequest request);

    List<MedicalRecordResponse> getMedicalRecordsByPatientProfile(UUID patientProfileId);

    MedicalRecordItemResponse counterNurseCreateBookingAndMedicalRecord(NurseCreateBookingRequest request);

    MedicalExaminationRecordItemResponse acceptMedicalExamination(String authorization,
                                                                  UUID medicalExaminationId,
                                                                  UUID doctorScheduleId);

    DoctorMedicalRecordResponse doctorGetMedicalExamination(String authorization, UUID medicalExaminationId);

    List<DoctorMedicalTestResponse> doctorCreateMedicalTest(String authorization,
                                                            UUID medicalExaminationId,
                                                            CreateMedicalTestRequest request);

    List<DoctorMedicalTestResponse> doctorGetMedicalTests(String authorization, UUID medicalExaminationId);

    List<DoctorMedicalTestResponse> doctorDeleteMedicalTest(String authorization,
                                                            UUID medicalExaminationId,
                                                            UUID medicalTestId);

    DoctorMedicalRecordResponse doctorUpdateMedicalRecord(String authorization,
                                                          UUID medicalExaminationId,
                                                          UpdateMedicalRecordRequest request);

    List<PrescriptionItemResponse> doctorAddMedicine(String authorization,
                                                     UUID medicalExaminationId,
                                                     AddMedicineRequest request);

    List<PrescriptionItemResponse> doctorGetMedicines(String authorization, UUID medicalExaminationId);

    List<PrescriptionItemResponse> doctorDeleteMedicine(String authorization,
                                                        UUID medicalExaminationId,
                                                        UUID prescriptionItemId);

    HistoryMedicalRecordResponse doctorGetHistoryMedicalExamination(String authorization,
                                                                    UUID medicalExaminationId,
                                                                    UUID historyId);

    MedicalExaminationRecordItemResponse completeMedicalExamination(String authorization,
                                                                    UUID medicalExaminationId);

    List<PatientHistoryMedicalRecord> patientGetMedicalRecords(String authorization);

    PaginationResponse<PatientHistoryMedicalRecord> patientGetMedicalRecordsByProfile(String authorization,
                                                                                      UUID patientProfileId,
                                                                                      int page,
                                                                                      int limit);

    PatientHistoryRecordDetails patientGetMedicalRecordDetails(String authorization, UUID medicalRecordId);

    HospitalAdmissionResponse doctorHospitalAdmission(String authorization,
                                                      UUID medicalExaminationId,
                                                      HospitalAdmissionRequest request);
}
