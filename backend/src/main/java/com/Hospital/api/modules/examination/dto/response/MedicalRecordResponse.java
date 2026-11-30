package com.Hospital.api.modules.examination.dto.response;

import com.Hospital.api.modules.schedule.dto.response.DoctorScheduleRoomResponse;
import com.Hospital.api.modules.pharmacy.dto.response.PrescriptionItemResponse;
import com.Hospital.api.modules.examination.constant.MedicalExamState;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.examination.entity.Icd10Code;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.pharmacy.entity.PrescriptionItem;
import com.Hospital.api.modules.organization.entity.Room;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public record MedicalRecordResponse(
        String roomName,
        String departmentName,
        String doctorName,
        String doctorEmail,
        LocalDate reExamDate,
        DoctorScheduleRoomResponse doctorSchedule,
        double price,
        List<PrescriptionItemResponse> prescription,
        String diagnosis,
        String icd10Code,
        String icd10Name,
        String icd10Group,
        String symptom,
        MedicalExamState state
) {
    public static MedicalRecordResponse from(MedicalExaminationRecord record, List<PrescriptionItemResponse> unusedPrescriptionParam) {
        Doctor doctor = record.getDoctorSchedule().getDoctor();
        Room room = record.getDoctorSchedule().getRoom();
        Prescription prescription = record.getPrescription();
        Icd10Code icd10 = record.getIcd10();

        return new MedicalRecordResponse(
                Optional.ofNullable(room).map(Room::getRoomName).orElse(null),
                Optional.ofNullable(room)
                        .map(Room::getDepartment)
                        .map(department -> department.getDepartmentName())
                        .orElse(null),
                doctor.getFullName(),
                resolveDoctorEmail(doctor),
                record.getReExaminationDate(),
                DoctorScheduleRoomResponse.from(record.getDoctorSchedule(), 0),
                prescription != null ? prescription.getTotalCost() : 0,
                resolvePrescriptionItems(prescription),
                record.getDiagnosis(),
                icd10 != null ? icd10.getCode() : null,
                icd10 != null ? icd10.getNameVi() : null,
                icd10 != null ? icd10.getGroupName() : null,
                record.getSymptom(),
                record.getState()
        );
    }

    private static String resolveDoctorEmail(Doctor doctor) {
        return Optional.ofNullable(doctor.getAccount())
                .map(account -> account.getEmail())
                .orElse("Chưa cập nhật");
    }

    private static List<PrescriptionItemResponse> resolvePrescriptionItems(Prescription prescription) {
        if (prescription == null || prescription.getPrescriptionItems() == null) {
            return List.of();
        }
        return prescription.getPrescriptionItems().stream()
                .filter(item -> !item.isDeleted())
                .map(PrescriptionItemResponse::from) //Take each PrescriptionItem and convert it into a PrescriptionItemResponse.
                .toList();
    }
}