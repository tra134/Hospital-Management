package com.Hospital.api.modules.inpatient.service.impl;

import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.inpatient.dto.request.UpdateDischargeDetailsRequest;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.inpatient.repository.DischargeRepository;
import com.Hospital.api.modules.inpatient.service.IDischargeServices;
import com.Hospital.api.modules.followup.service.IFollowUpReminderServices;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class DischargeServicesImpl implements IDischargeServices {
    private final DischargeRepository dischargeRepository;
    private final IDoctorServices doctorServices;
    private final IFollowUpReminderServices followUpReminderServices;

    public DischargeServicesImpl(
            DischargeRepository dischargeRepository,
            IDoctorServices doctorServices,
            IFollowUpReminderServices followUpReminderServices) {
        this.dischargeRepository = dischargeRepository;
        this.doctorServices = doctorServices;
        this.followUpReminderServices = followUpReminderServices;
    }

    /**
     * Returns the Discharge for this admission, creating one if it doesn't exist.
     * NOTE: has a side effect — if the admission isn't yet DISCHARGED, this rolls
     * dischargeDate forward to today and persists it. Not a pure read.
     */
    @Override
    @Transactional
    public Discharge getDischargeByHospitalAdmission(HospitalAdmission hospitalAdmission) {
        Discharge discharge = hospitalAdmission.getDischarge();
        if (discharge != null) {
            if (hospitalAdmission.getState() != HospitalAdmissionState.DISCHARGED) {
                discharge.setDischargeDate(LocalDate.now(DateCommon.ZONE));
                dischargeRepository.save(discharge);
            }
            return discharge;
        }

        discharge = new Discharge();
        discharge.setDischargeDate(LocalDate.now(DateCommon.ZONE));
        discharge.setHospitalAdmission(hospitalAdmission);
        dischargeRepository.save(discharge);

        return discharge;
    }

    @Override
    @Transactional
    public Discharge updateDischargeDetails(
            HospitalAdmission hospitalAdmission,
            UpdateDischargeDetailsRequest request,
            Nurse inpatientNurse
    ) {
        Discharge discharge = getDischargeByHospitalAdmission(hospitalAdmission);
        discharge.setDischargeSummary(request.dischargeSummary());
        discharge.setTreatments(request.treatments());
        discharge.setNote(request.note());
        discharge.setReExaminationDate(request.reExaminationDate());

        // doctorId == null means "no change" here, not "clear the doctor".
        if (request.doctorId() != null) {
            Doctor doctor = doctorServices.getDoctorById(request.doctorId());
            discharge.setDoctor(doctor);
        }

        discharge.setNurse(inpatientNurse);
        dischargeRepository.save(discharge);
        followUpReminderServices.syncFromDischarge(discharge);

        return discharge;
    }

    @Override
    public boolean isPaidDischarge(HospitalAdmission hospitalAdmission) {
        Discharge discharge = hospitalAdmission.getDischarge();
        if (discharge == null) {
            return false;
        }
        Transaction transaction = discharge.getTransaction();
        return transaction != null
                && transaction.getStatus() == TransactionStatus.SUCCESS
                && hospitalAdmission.getPaidDischargeFee();
    }

    @Override
    public void saveDischarge(Discharge discharge) {
        dischargeRepository.save(discharge);
    }
}