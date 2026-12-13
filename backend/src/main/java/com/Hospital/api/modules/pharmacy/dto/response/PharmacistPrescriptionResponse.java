package com.Hospital.api.modules.pharmacy.dto.response;

import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.pharmacy.constant.MedicineUnit;
import com.Hospital.api.modules.pharmacy.entity.Medicine;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.pharmacy.entity.PrescriptionItem;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.Staff;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PharmacistPrescriptionResponse(
        UUID prescriptionId,
        String prescriptionCode,
        String patientName,
        LocalDate patientDateOfBirth,
        String doctorName,
        String departmentName,
        String diagnosis,
        Instant createdAt,
        double totalCost,
        boolean dispensed,
        String pharmacistName,
        List<Item> items
) {
    public record Item(
            UUID prescriptionItemId,
            Integer medicineId,
            String medicineName,
            MedicineUnit unit,
            int quantity,
            Integer stock,
            String dosageInstruction,
            BigDecimal totalCost
    ) {
        static Item from(PrescriptionItem item) {
            Medicine medicine = item.getMedicine();
            return new Item(
                    item.getPrescriptionItemId(),
                    medicine == null ? null : medicine.getMedicineId(),
                    medicine == null ? null : medicine.getMedicineName(),
                    medicine == null ? null : medicine.getUnit(),
                    item.getQuantity(),
                    medicine == null ? null : medicine.getQuantity(),
                    item.getDosageInstruction(),
                    item.getTotalCost()
            );
        }
    }

    /** A prescription comes from an examination record or, for inpatients, from a discharge. */
    public static PharmacistPrescriptionResponse from(Prescription prescription, List<PrescriptionItem> items) {
        MedicalExaminationRecord record = prescription.getMedicalExaminationRecord();
        HospitalAdmission admission = prescription.getDischarge() == null
                ? null
                : prescription.getDischarge().getHospitalAdmission();

        PatientProfile patient = null;
        String doctorName = null;
        String departmentName = null;
        String diagnosis = null;
        if (record != null) {
            patient = record.getPatientProfile();
            diagnosis = record.getDiagnosis();
            Doctor doctor = record.getDoctorSchedule() == null ? null : record.getDoctorSchedule().getDoctor();
            if (doctor != null) {
                doctorName = doctor.getFullName();
                departmentName = doctor.getDepartment() == null ? null : doctor.getDepartment().getDepartmentName();
            }
        } else if (admission != null) {
            patient = admission.getPatientProfile();
            diagnosis = admission.getDiagnosis();
            doctorName = admission.getDoctorName();
            departmentName = admission.getDepartment() == null ? null : admission.getDepartment().getDepartmentName();
        }

        Staff pharmacist = prescription.getPharmacist();
        return new PharmacistPrescriptionResponse(
                prescription.getPrescriptionId(),
                prescription.getPrescriptionCode(),
                patient == null ? null : patient.getFullName(),
                patient == null ? null : patient.getDateOfBirth(),
                doctorName,
                departmentName,
                diagnosis,
                prescription.getCreatedAt(),
                prescription.getTotalCost(),
                pharmacist != null,
                pharmacist == null ? null : pharmacist.getFullName(),
                items.stream().map(Item::from).toList()
        );
    }
}
