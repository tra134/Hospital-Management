package com.Hospital.api.modules.inpatient.service;

import com.Hospital.api.modules.inpatient.dto.request.UpdateDischargeDetailsRequest;
import com.Hospital.api.modules.inpatient.dto.response.DischargeDetailsResponse;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.staff.entity.Nurse;

import java.util.UUID;

public interface IDischargeServices {
    Discharge getDischargeByHospitalAdmission(HospitalAdmission hospitalAdmission);

    Discharge updateDischargeDetails(
            HospitalAdmission hospitalAdmission,
            UpdateDischargeDetailsRequest request,
            Nurse inpatientNurse
    );

    boolean isPaidDischarge(HospitalAdmission hospitalAdmission);

    void saveDischarge(Discharge discharge);
}