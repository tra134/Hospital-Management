package com.Hospital.api.modules.inpatient.service.impl;

import com.Hospital.api.modules.inpatient.dto.request.UpdateDailyHospitalAdmissionDetailsRequest;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.entity.HospitalizationDetail;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.modules.inpatient.repository.HospitalizationDetailRepository;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import com.Hospital.api.modules.inpatient.service.IHospitalizationDetailServices;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import static com.Hospital.api.common.util.DateCommon.ZONE;

@Slf4j
@Service
public class HospitalizationDetailServicesImpl implements IHospitalizationDetailServices {

    // One row per admission and day is enforced by a unique constraint on
    // (hospital_admission_hospital_admission_id, hospitalization_date). Two requests that race to create the same day
    // both try to insert; the loser gets a constraint error and reads the winner's row instead.
    // This works across several server instances, unlike the in-memory lock it replaces.

    private final HospitalizationDetailRepository hospitalizationDetailRepository;
    private final IDoctorServices doctorServices;

    public HospitalizationDetailServicesImpl(
            HospitalizationDetailRepository hospitalizationDetailRepository,
            IDoctorServices doctorServices
    ) {
        this.hospitalizationDetailRepository = hospitalizationDetailRepository;
        this.doctorServices = doctorServices;
    }

    private boolean isNotTodayOrYesterday(LocalDate date) {
        LocalDate today = LocalDate.now(ZONE);
        LocalDate yesterday = today.minusDays(1);
        return !date.equals(today) && !date.equals(yesterday);
    }

    @Override
    public HospitalizationDetail updateDailyHospitalAdmissionDetails(
            Nurse nurse,
            HospitalAdmission hospitalAdmission,
            UpdateDailyHospitalAdmissionDetailsRequest request
    ) {
        LocalDate hospitalizationDate = request.date();
        if (isNotTodayOrYesterday(hospitalizationDate)) {
            throw new BadRequestException("Invalid date");
        }

        // Get-or-create the day's entry, rather than failing when it doesn't exist yet.
        HospitalizationDetail details = getDailyHospitalAdmissionDetails(nurse, hospitalAdmission, hospitalizationDate);

        details.setNurse(nurse);
        details.setDiagnosis(request.diagnosis());
        details.setDiseaseProgression(request.diseaseProgression());
        details.setSymptom(request.symptom());
        details.setTemperature(request.temperature());
        details.setBloodPressure(request.bloodPressure());
        details.setHeartRate(request.heartRate());

        if (request.doctorId() != null) {
            Doctor doctor = doctorServices.getDoctorById(request.doctorId());
            details.setTreatingDoctor(doctor);
        }

        hospitalizationDetailRepository.save(details);
        return details;
    }

    // Not @Transactional on purpose: the failed insert must not poison a surrounding transaction,
    // and the re-read must see the row the other request committed.
    @Override
    public HospitalizationDetail getDailyHospitalAdmissionDetails(
            Nurse nurse,
            HospitalAdmission hospitalAdmission,
            LocalDate date
    ) {
        HospitalizationDetail existing = find(hospitalAdmission, date);
        if (existing != null) {
            return existing;
        }

        HospitalizationDetail details = new HospitalizationDetail();
        details.setHospitalAdmission(hospitalAdmission);
        details.setHospitalizationDate(date);
        details.setTreatmentMedicines(new ArrayList<>());
        try {
            return hospitalizationDetailRepository.saveAndFlush(details);
        } catch (DataIntegrityViolationException e) {
            HospitalizationDetail winner = find(hospitalAdmission, date);
            if (winner == null) {
                throw e;
            }
            log.info("Daily detail of admission {} on {} was created by another request",
                    hospitalAdmission.getHospitalAdmissionCode(), date);
            return winner;
        }
    }

    @Override
    public HospitalizationDetail getDailyHospitalAdmissionDetailsOrNull(
            Nurse nurse,
            HospitalAdmission hospitalAdmission,
            LocalDate date
    ) {
        return find(hospitalAdmission, date);
    }

    // Old data may hold several rows for one day; the first one by id is used so reads stay stable.
    private HospitalizationDetail find(HospitalAdmission hospitalAdmission, LocalDate date) {
        return hospitalizationDetailRepository
                .findFirstByHospitalAdmissionAndHospitalizationDateOrderByHospitalizationDetailIdAsc(
                        hospitalAdmission, date)
                .orElse(null);
    }
}
