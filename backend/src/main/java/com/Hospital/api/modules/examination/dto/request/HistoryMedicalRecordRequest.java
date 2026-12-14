package com.Hospital.api.modules.examination.dto.request;

import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;

import java.time.LocalDate;
import java.util.UUID;

/** One line of the patient's visit history, from any department. */
public record HistoryMedicalRecordRequest(
        UUID medicalRecordId,
        LocalDate date,
        String departmentName
) {
    public static HistoryMedicalRecordRequest from(MedicalExaminationRecord record) {
        DoctorSchedule schedule = record.getDoctorSchedule();
        return new HistoryMedicalRecordRequest(
                record.getMedicalExaminationRecordId(),
                schedule != null ? schedule.getDate() : null,
                departmentName(record)
        );
    }

    /** The department of the examined service, or of the doctor when the service has none. */
    public static String departmentName(MedicalExaminationRecord record) {
        DoctorSchedule schedule = record.getDoctorSchedule();
        Department department = schedule != null && schedule.getMedicalService() != null
                ? schedule.getMedicalService().getDepartment()
                : null;
        if (department == null) {
            Doctor doctor = schedule != null ? schedule.getDoctor() : null;
            department = doctor != null ? doctor.getDepartment() : null;
        }
        return department != null ? department.getDepartmentName() : null;
    }
}
