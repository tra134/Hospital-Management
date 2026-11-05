package com.Hospital.api.services;

import com.Hospital.api.dto.request.nurse.UpdateDailyHospitalAdmissionDetailsRequest;
import com.Hospital.api.entity.HospitalAdmission;
import com.Hospital.api.entity.HospitalizationDetail;
import com.Hospital.api.modules.staff.entity.Nurse;

import java.time.LocalDate;

public interface IHospitalizationDetailServices {
    HospitalizationDetail updateDailyHospitalAdmissionDetails(
            Nurse nurse,
            HospitalAdmission hospitalAdmission,
            UpdateDailyHospitalAdmissionDetailsRequest request
    );

    HospitalizationDetail getDailyHospitalAdmissionDetails(
            Nurse nurse,
            HospitalAdmission hospitalAdmission,
            LocalDate date
    );

    HospitalizationDetail getDailyHospitalAdmissionDetailsOrNull(
            Nurse nurse,
            HospitalAdmission hospitalAdmission,
            LocalDate date
    );
}