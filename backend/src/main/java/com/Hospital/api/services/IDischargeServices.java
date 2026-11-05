package com.Hospital.api.services;

import com.Hospital.api.dto.request.nurse.UpdateDischargeDetailsRequest;
import com.Hospital.api.dto.response.nurse.DischargeDetailsResponse;
import com.Hospital.api.entity.Discharge;
import com.Hospital.api.entity.HospitalAdmission;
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