package com.Hospital.api.modules.inpatient.service;

import com.Hospital.api.modules.inpatient.dto.request.UpdateDailyHospitalAdmissionDetailsRequest;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.entity.HospitalizationDetail;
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