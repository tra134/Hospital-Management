package com.Hospital.api.dto.response;

import com.Hospital.api.entity.MedicalTest;

import java.util.Date;
import java.util.Optional;

public record MedicalTestResultResponse(
        String doctorName,
        String laboratoryTechnicianName,
        String serviceName,
        String testResult,
        String resultFileUrl,
        Date date,
        String note
) {
    public static MedicalTestResultResponse from(MedicalTest medicalTest) {
        return new MedicalTestResultResponse(
                resolveDoctorName(medicalTest),
                Optional.ofNullable(medicalTest.getLaboratoryTechnician())
                        .map(tech -> tech.getFullName())
                        .orElse(null),
                Optional.ofNullable(medicalTest.getMedicalService())
                        .map(service -> service.getServiceName())
                        .orElse(null),
                medicalTest.getTestResult(),
                medicalTest.getResultFileUrl(),
                medicalTest.getDate(),
                medicalTest.getNote()
        );
    }

    private static String resolveDoctorName(MedicalTest medicalTest) {
        if (medicalTest.getMedicalExaminationRecord() == null
                || medicalTest.getMedicalExaminationRecord().getDoctorSchedule() == null
                || medicalTest.getMedicalExaminationRecord().getDoctorSchedule().getDoctor() == null) {
            return null;
        }
        return medicalTest.getMedicalExaminationRecord().getDoctorSchedule().getDoctor().getFullName();
    }
}