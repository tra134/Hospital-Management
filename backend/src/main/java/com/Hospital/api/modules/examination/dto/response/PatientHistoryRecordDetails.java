package com.Hospital.api.modules.examination.dto.response;

import com.Hospital.api.modules.examination.entity.Icd10Code;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.patient.dto.response.PatientProfileItemResponse;
import com.Hospital.api.modules.pharmacy.dto.response.PrescriptionItemResponse;

import java.time.LocalDate;
import java.util.List;

public record PatientHistoryRecordDetails(
        PatientProfileItemResponse patientProfile,
        String bookingCode,
        LocalDate date,
        String doctorName,
        String departmentName,
        String symptom,
        String diagnosis,
        String icd10Code,
        String icd10Name,
        String icd10Group,
        List<PrescriptionItemResponse> prescriptionItems,
        LocalDate reExaminationDate
) {
    public static PatientHistoryRecordDetails from(MedicalExaminationRecord record) {
        var doctor = record.getDoctorSchedule().getDoctor();
        Icd10Code icd10 = record.getIcd10();
        return new PatientHistoryRecordDetails(
                PatientProfileItemResponse.from(record.getPatientProfile()),
                record.getBooking().getBookingCode(),
                record.getDoctorSchedule().getDate(),
                doctor.getFullName(),
                doctor.getDepartment().getDepartmentName(),
                record.getSymptom(),
                record.getDiagnosis(),
                icd10 != null ? icd10.getCode() : null,
                icd10 != null ? icd10.getNameVi() : null,
                icd10 != null ? icd10.getGroupName() : null,
                record.getPrescription() == null ? null : record.getPrescription().getPrescriptionItems().stream()
                        .filter(item -> !item.isDeleted())
                        .map(PrescriptionItemResponse::from)
                        .toList(),
                record.getReExaminationDate()
        );
    }
}
