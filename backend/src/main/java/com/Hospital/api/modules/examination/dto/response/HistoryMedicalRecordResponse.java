package com.Hospital.api.modules.examination.dto.response;

import com.Hospital.api.modules.examination.dto.request.HistoryMedicalRecordRequest;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.pharmacy.dto.response.PrescriptionItemResponse;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** A past medical record shown to the doctor as history. */
public record HistoryMedicalRecordResponse(
        MedicalRecordPatient patient,
        Instant createdAt,
        String symptom,
        String diagnosis,
        LocalDate date,
        String doctorName,
        String departmentName,
        List<DoctorMedicalTestResponse> medicalTests,
        List<PrescriptionItemResponse> prescriptionItems,
        LocalDate reExaminationDate
) {
    public static HistoryMedicalRecordResponse from(MedicalExaminationRecord record) {
        return new HistoryMedicalRecordResponse(
                MedicalRecordPatient.from(record.getPatientProfile(), record.getPatient().getPatientCode()),
                record.getCreatedDate(),
                record.getSymptom(),
                record.getDiagnosis(),
                record.getDoctorSchedule().getDate(),
                record.getDoctorSchedule().getDoctor().getFullName(),
                HistoryMedicalRecordRequest.departmentName(record),
                record.getMedicalTest().stream()
                        .filter(medicalTest -> !medicalTest.isDeleted())
                        .map(DoctorMedicalTestResponse::from)
                        .toList(),
                record.getPrescription() == null ? null : record.getPrescription().getPrescriptionItems().stream()
                        .filter(item -> !item.isDeleted())
                        .map(PrescriptionItemResponse::from)
                        .toList(),
                record.getReExaminationDate()
        );
    }
}
