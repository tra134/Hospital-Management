package com.Hospital.api.modules.examination.dto.response;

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
        List<PrescriptionItemResponse> prescriptionItems,
        LocalDate reExaminationDate
) {
    public static PatientHistoryRecordDetails from(MedicalExaminationRecord record) {
        var doctor = record.getDoctorSchedule().getDoctor();
        return new PatientHistoryRecordDetails(
                PatientProfileItemResponse.from(record.getPatientProfile()),
                record.getBooking().getBookingCode(),
                record.getDoctorSchedule().getDate(),
                doctor.getFullName(),
                doctor.getDepartment().getDepartmentName(),
                record.getSymptom(),
                record.getDiagnosis(),
                record.getPrescription() == null ? null : record.getPrescription().getPrescriptionItems().stream()
                        .filter(item -> !item.isDeleted())
                        .map(PrescriptionItemResponse::from)
                        .toList(),
                record.getReExaminationDate()
        );
    }
}
