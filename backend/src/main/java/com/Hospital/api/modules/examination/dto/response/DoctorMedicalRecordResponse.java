package com.Hospital.api.modules.examination.dto.response;

import com.Hospital.api.modules.examination.dto.request.HistoryMedicalRecordRequest;
import com.Hospital.api.modules.examination.constant.MedicalExamState;
import com.Hospital.api.modules.examination.entity.Icd10Code;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record DoctorMedicalRecordResponse(
        MedicalRecordPatient patient,
        Instant createdAt,
        String symptom,
        String diagnosis,
        String icd10Code,
        String icd10Name,
        String icd10Group,
        List<HistoryMedicalRecordRequest> history,
        LocalDate dateOfReExamination,
        MedicalExamState state
) {
    public static DoctorMedicalRecordResponse from(MedicalExaminationRecord record,
                                                   List<MedicalExaminationRecord> history) {
        Icd10Code icd10 = record.getIcd10();
        return new DoctorMedicalRecordResponse(
                MedicalRecordPatient.from(record.getPatientProfile(), record.getPatient().getPatientCode()),
                record.getCreatedDate(),
                record.getSymptom(),
                record.getDiagnosis(),
                icd10 != null ? icd10.getCode() : null,
                icd10 != null ? icd10.getNameVi() : null,
                icd10 != null ? icd10.getGroupName() : null,
                history.stream().map(HistoryMedicalRecordRequest::from).toList(),
                record.getReExaminationDate(),
                record.getState()
        );
    }
}
