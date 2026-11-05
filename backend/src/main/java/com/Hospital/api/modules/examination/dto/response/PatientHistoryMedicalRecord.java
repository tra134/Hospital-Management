package com.Hospital.api.modules.examination.dto.response;

import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** A patient profile's finished medical records, as listed in the patient app. */
public record PatientHistoryMedicalRecord(
        String profileName,
        List<Item> items
) {
    public record Item(
            UUID medicalRecordId,
            String departmentName,
            String doctorName,
            LocalDate date
    ) {
        static Item from(MedicalExaminationRecord record) {
            var doctor = record.getDoctorSchedule().getDoctor();
            return new Item(
                    record.getMedicalExaminationRecordId(),
                    doctor.getDepartment().getDepartmentName(),
                    doctor.getFullName(),
                    record.getDoctorSchedule().getDate()
            );
        }
    }

    public static PatientHistoryMedicalRecord from(String profileName, List<MedicalExaminationRecord> records) {
        return new PatientHistoryMedicalRecord(profileName, records.stream().map(Item::from).toList());
    }
}
