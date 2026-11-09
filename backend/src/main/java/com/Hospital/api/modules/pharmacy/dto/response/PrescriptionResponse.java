package com.Hospital.api.modules.pharmacy.dto.response;

import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.pharmacy.entity.Prescription;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public record PrescriptionResponse(
        UUID prescriptionId,
        String departmentName,
        Instant examinationDate
) {
    public static PrescriptionResponse from(Prescription prescription) {
        String departmentName = Optional.ofNullable(prescription.getMedicalExaminationRecord())
                .map(MedicalExaminationRecord::getDoctorSchedule)
                .map(schedule -> schedule.getDoctor())
                .map(doctor -> doctor.getDepartment())
                .map(department -> department.getDepartmentName())
                .orElse(null);

        return new PrescriptionResponse(
                prescription.getPrescriptionId(),
                departmentName,
                prescription.getCreatedAt()
        );
    }
}
