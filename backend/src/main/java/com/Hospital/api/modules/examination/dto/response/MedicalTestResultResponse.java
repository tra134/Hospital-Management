package com.Hospital.api.modules.examination.dto.response;

import java.time.LocalDate;
import com.Hospital.api.modules.examination.entity.MedicalTest;

import java.util.Optional;

public record MedicalTestResultResponse(
        String doctorName,
        String laboratoryTechnicianName,
        String serviceName,
        String testResult,
        String resultFileUrl,
        LocalDate date,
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