package com.Hospital.api.modules.inpatient.service;

import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.inpatient.dto.request.HospitalAdmissionDetailsRequest;
import com.Hospital.api.modules.inpatient.dto.request.UpdateRoomHospitalAdmissionRequest;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.staff.entity.Nurse;

import java.util.List;
import java.util.UUID;

public interface IHospitalAdmissionServices {
    boolean updateRoomHospitalAdmission(
            String authorization,
            UpdateRoomHospitalAdmissionRequest updateRoomHospitalAdmission
    );

    HospitalAdmissionDetailsRequest getHospitalAdmissionDetailsRequest(
            String nurseAuthorization,
            String hospitalAdmissionCode
    );

    List<HospitalAdmission> findByRoomAndStateAndDeletedIsFalse(
            int roomId,
            HospitalAdmissionState state,
            String patientName
    );

    HospitalAdmission findHospitalAdmissionById(UUID hospitalAdmissionId);

    HospitalAdmission checkNursePermissionForHospitalAdmission(
            String nurseAuthorization,
            UUID hospitalAdmissionId
    );

    HospitalAdmission checkNursePermissionForHospitalAdmission(
            Nurse nurse,
            UUID hospitalAdmissionId
    );

    void saveHospitalAdmission(HospitalAdmission hospitalAdmission);

    boolean confirmDischarge(
            String inpatientNurseAuthorization,
            UUID hospitalizationId
    );
}