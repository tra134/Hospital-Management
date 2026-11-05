package com.Hospital.api.modules.examination.dto.response;

import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.examination.entity.MedicalTest;

import java.util.Optional;

public record MedicalTestResponse(
        String doctorName,
        String departmentName,
        String serviceName,
        double price
) {
    public static MedicalTestResponse from(MedicalTest medicalTest) {
        Doctor doctor = resolveDoctor(medicalTest);
        MedicalService medicalService = medicalTest.getMedicalService();

        return new MedicalTestResponse(
                doctor != null ? doctor.getFullName() : null,
                resolveDepartmentName(doctor),
                medicalService != null ? medicalService.getServiceName() : null,
                medicalService != null ? medicalService.getPrice() : 0
        );
    }

    private static Doctor resolveDoctor(MedicalTest medicalTest) {
        MedicalExaminationRecord record = medicalTest.getMedicalExaminationRecord();
        if (record == null || record.getDoctorSchedule() == null) {
            return null;
        }
        return record.getDoctorSchedule().getDoctor();
    }

    private static String resolveDepartmentName(Doctor doctor) {
        return Optional.ofNullable(doctor)
                .map(d -> d.getDepartment())
                .map(department -> department.getDepartmentName())
                .orElse(null);
    }
}