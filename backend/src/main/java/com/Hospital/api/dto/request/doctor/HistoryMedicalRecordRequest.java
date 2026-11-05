package com.Hospital.api.dto.response.doctor;

import com.Hospital.api.entity.Department;
import com.Hospital.api.entity.Doctor;
import com.Hospital.api.entity.DoctorSchedule;
import com.Hospital.api.entity.MedicalExaminationRecord;

import java.time.LocalDate;
import java.util.UUID;

public record HistoryMedicalRecordResponse(
        UUID medicalRecordId,
        LocalDate date,
        String departmentName
) {
    public static HistoryMedicalRecordResponse from(MedicalExaminationRecord record) {
        DoctorSchedule schedule = record.getDoctorSchedule();
        Doctor doctor = schedule != null ? schedule.getDoctor() : null;
        Department department = doctor != null ? doctor.getDepartment() : null;

        return new HistoryMedicalRecordResponse(
                record.getMedicalExaminationRecordId(),
                schedule != null ? schedule.getDate() : null,
                department != null ? department.getDepartmentName() : null
        );
    }
}