package com.Hospital.api.modules.examination.dto.response;

import java.time.LocalDate;
import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.examination.constant.MedicalTestState;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.address.entity.Ward;

import java.util.Optional;
import java.util.UUID;

public record MedicalTestRecordResponse(
        UUID medicalTestId,
        String patientName,
        Gender patientGender,
        LocalDate patientDateOfBirth,
        String patientCode,
        String patientAddress,
        String patientPhoneNumber,
        String note,
        String serviceName,
        int queueNumber,
        MedicalTestState state
) {
    public static MedicalTestRecordResponse from(MedicalExaminationRecord examinationRecord,
                                                 MedicalTest medicalTest) {
        PatientProfile patientProfile = examinationRecord.getPatientProfile();

        return new MedicalTestRecordResponse(
                medicalTest.getMedicalTestId(),
                patientProfile.getFullName(),
                patientProfile.getGender(),
                patientProfile.getDateOfBirth(),
                patientProfile.getPatient() != null ? patientProfile.getPatient().getPatientCode() : null,
                resolveAddress(patientProfile),
                patientProfile.getPhoneNumber(),
                medicalTest.getNote(),
                medicalTest.getMedicalService() != null ? medicalTest.getMedicalService().getServiceName() : null,
                medicalTest.getQueueNumber(),
                medicalTest.getState()
        );
    }

    private static String resolveAddress(PatientProfile patientProfile) {
        Ward ward = patientProfile.getWard();
        if (ward == null) {
            return patientProfile.getStreetName();
        }
        return String.format("%s, %s, %s, %s",
                patientProfile.getStreetName(),
                ward.getWardName(),
                Optional.ofNullable(ward.getDistrict()).map(d -> d.getDistrictName()).orElse(""),
                Optional.ofNullable(ward.getDistrict())
                        .map(d -> d.getProvince())
                        .map(p -> p.getProvinceName())
                        .orElse("")
        );
    }
}