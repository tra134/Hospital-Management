package com.Hospital.api.modules.inpatient.dto.response;

import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.inpatient.entity.HospitalizationDetail;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record HospitalizationDetailResponse(
        UUID hospitalizationDetailId,
        LocalDate hospitalizationDate,
        String bloodPressure,
        String diagnosis,
        String diseaseProgression,
        String heartRate,
        String symptom,
        String temperature,
        BigDecimal totalFee,
        Instant updatedAt,
        UUID doctorId,
        String doctorName,
        Degree doctorDegree
) {
    public static HospitalizationDetailResponse from(HospitalizationDetail detail) {
        Doctor doctor = detail.getTreatingDoctor();

        return new HospitalizationDetailResponse(
                detail.getHospitalizationDetailId(),
                detail.getHospitalizationDate(),
                detail.getBloodPressure(),
                detail.getDiagnosis(),
                detail.getDiseaseProgression(),
                detail.getHeartRate(),
                detail.getSymptom(),
                detail.getTemperature(),
                detail.getTotalFee(),
                detail.getUpdatedAt(),
                doctor != null ? doctor.getStaffId() : null,
                doctor != null ? doctor.getFullName() : null,
                doctor != null ? doctor.getDegree() : null
        );
    }
}