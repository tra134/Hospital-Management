package com.Hospital.api.modules.examination.dto.request;

import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;

import java.time.LocalDate;
import java.util.UUID;

public record HistoryMedicalRecordRequest(
        UUID medicalRecordId,
        LocalDate date,
        String departmentName
) {
    public static HistoryMedicalRecordRequest from(MedicalExaminationRecord record) {
        DoctorSchedule schedule = record.getDoctorSchedule();
        Doctor doctor = schedule != null ? schedule.getDoctor() : null;
        Department department = doctor != null ? doctor.getDepartment() : null;

        return new HistoryMedicalRecordRequest(
                record.getMedicalExaminationRecordId(),
                schedule != null ? schedule.getDate() : null,
                department != null ? department.getDepartmentName() : null
        );
    }
}