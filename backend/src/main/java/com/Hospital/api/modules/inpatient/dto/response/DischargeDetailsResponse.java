package com.Hospital.api.modules.inpatient.dto.response;

import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.staff.entity.Doctor;

import java.time.LocalDate;
import java.util.UUID;

public record DischargeDetailsResponse(
        String dischargeSummary,
        String treatments,
        String note,
        LocalDate dischargeDate,
        LocalDate reExaminationDate,
        UUID doctorId,
        String doctorName,
        Degree doctorDegree
) {
    public static DischargeDetailsResponse from(Discharge discharge) {
        Doctor doctor = discharge.getDoctor();

        return new DischargeDetailsResponse(
                discharge.getDischargeSummary(),
                discharge.getTreatments(),
                discharge.getNote(),
                discharge.getDischargeDate(),
                discharge.getReExaminationDate(),
                doctor != null ? doctor.getStaffId() : null,
                doctor != null ? doctor.getFullName() : null,
                doctor != null ? doctor.getDegree() : null
        );
    }
}