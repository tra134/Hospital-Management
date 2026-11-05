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
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

@Service
public class HospitalizationDetailServicesImpl implements IHospitalizationDetailServices {

    // TODO: in-memory locks only protect a single JVM instance and this map never
    // evicts entries (slow memory leak). Consider a DB-level unique constraint on
    // (hospital_admission_id, hospitalization_date) + handling the conflict on insert,
    // or a pessimistic lock on the repository query, if this service is ever scaled
    // horizontally.
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final HospitalizationDetailRepository hospitalizationDetailRepository;
    private final IDoctorServices doctorServices;
    private final Map<String, Lock> lockMap;

    public HospitalizationDetailServicesImpl(
            HospitalizationDetailRepository hospitalizationDetailRepository,
            IDoctorServices doctorServices
    ) {
        this.hospitalizationDetailRepository = hospitalizationDetailRepository;
        this.doctorServices = doctorServices;
        this.lockMap = new ConcurrentHashMap<>();
    }

    private String getLockKey(HospitalAdmission hospitalAdmission,
                              LocalDate date) {
        return hospitalAdmission.getHospitalAdmissionId().toString() + "_" + date;
    }

    private Lock getLock(HospitalAdmission hospitalAdmission,
                         LocalDate date) {
        String key = getLockKey(hospitalAdmission, date);
        return lockMap.computeIfAbsent(key, k -> new ReentrantLock());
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

    @Override
    public HospitalizationDetail getDailyHospitalAdmissionDetails(
            Nurse nurse,
            HospitalAdmission hospitalAdmission,
            LocalDate date
    ) {
        Lock lock = getLock(hospitalAdmission, date);
        lock.lock();
        try {
            Optional<HospitalizationDetail> optional = hospitalizationDetailRepository
                    .findByHospitalAdmissionAndHospitalizationDate(hospitalAdmission, date);

            HospitalizationDetail details;
            if (optional.isEmpty()) {
                details = new HospitalizationDetail();
                details.setHospitalAdmission(hospitalAdmission);
                details.setHospitalizationDate(date);
                details.setTreatmentMedicines(new ArrayList<>());
                hospitalizationDetailRepository.save(details);
            } else {
                details = optional.get();
            }

            return details;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public HospitalizationDetail getDailyHospitalAdmissionDetailsOrNull(
            Nurse nurse,
            HospitalAdmission hospitalAdmission,
            LocalDate date
    ) {
        Lock lock = getLock(hospitalAdmission, date);
        lock.lock();
        try {
            return hospitalizationDetailRepository
                    .findByHospitalAdmissionAndHospitalizationDate(hospitalAdmission, date)
                    .orElse(null);
        } finally {
            lock.unlock();
        }
    }
}