package com.Hospital.api.modules.examination.dto.response;

import com.Hospital.api.modules.examination.dto.request.HistoryMedicalRecordRequest;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record DoctorMedicalRecordResponse(
        MedicalRecordPatient patient,
        Instant createdAt,
        String symptom,
        String diagnosis,
        List<HistoryMedicalRecordRequest> history,
        LocalDate dateOfReExamination
) {
    public static DoctorMedicalRecordResponse from(MedicalExaminationRecord record,
                                                   List<MedicalExaminationRecord> history) {
        return new DoctorMedicalRecordResponse(
                MedicalRecordPatient.from(record.getPatientProfile(), record.getPatient().getPatientCode()),
                record.getCreatedDate(),
                record.getSymptom(),
                record.getDiagnosis(),
                history.stream().map(HistoryMedicalRecordRequest::from).toList(),
                record.getReExaminationDate()
        );
    }
}
