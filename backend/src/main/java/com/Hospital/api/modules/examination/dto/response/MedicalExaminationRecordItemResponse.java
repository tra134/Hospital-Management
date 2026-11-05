package com.Hospital.api.modules.examination.dto.response;

import com.Hospital.api.modules.examination.constant.MedicalExamState;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.patient.entity.PatientProfile;

import java.util.Optional;
import java.util.UUID;

public record MedicalExaminationRecordItemResponse(
        UUID medicalExaminationRecordId,
        String patientName,
        String patientCode,
        String symptom,
        String diagnosis,
        MedicalExamState state
) {
    public static MedicalExaminationRecordItemResponse from(MedicalExaminationRecord record) {
        PatientProfile profile = record.getPatientProfile();
        return new MedicalExaminationRecordItemResponse(
                record.getMedicalExaminationRecordId(),
                Optional.ofNullable(profile).map(p -> p.getFullName()).orElse(null),
                Optional.ofNullable(profile)
                        .map(p -> p.getPatient())
                        .map(patient -> patient.getPatientCode())
                        .orElse(null),
                record.getSymptom(),
                record.getDiagnosis(),
                record.getState()
        );
    }
}