package com.Hospital.api.dto.response.admin;

import com.Hospital.api.dto.response.nurse.DischargeDetailsResponse;
import com.Hospital.api.entity.Discharge;
import com.Hospital.api.modules.staff.entity.Nurse;

import java.util.UUID;

public record DischargeResponse(
        DischargeDetailsResponse dischargeDetail,
        DischargeResponse.NurseInfo nurse
) {
    public static DischargeResponse from(Discharge discharge) {
        Nurse nurse = discharge.getNurse();

        return new DischargeResponse(
                DischargeDetailsResponse.from(discharge),
                nurse != null ? new NurseInfo(nurse.getStaffId(), nurse.getFullName()) : null
        );
    }

    public record NurseInfo(UUID nurseId, String nurseName) {
    }
}