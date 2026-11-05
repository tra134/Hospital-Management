package com.Hospital.api.modules.pharmacy.service.impl;

import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.pharmacy.repository.PrescriptionRepository;
import com.Hospital.api.modules.pharmacy.service.IPrescriptionServices;
import org.springframework.stereotype.Service;

import java.util.ArrayList;

@Service
public class PrescriptionServicesImpl implements IPrescriptionServices {
    private final PrescriptionRepository prescriptionRepository;

    public PrescriptionServicesImpl(PrescriptionRepository prescriptionRepository) {
        this.prescriptionRepository = prescriptionRepository;
    }

    @Override
    public Prescription getPrescription(Discharge discharge) {
        Prescription prescription = discharge.getPrescription();
        return prescription != null ? prescription : createPrescription(discharge, null);
    }

    @Override
    public Prescription getPrescription(MedicalExaminationRecord medicalExaminationRecord) {
        Prescription prescription = medicalExaminationRecord.getPrescription();
        return prescription != null ? prescription : createPrescription(null, medicalExaminationRecord);
    }

    @Override
    public void savePrescription(Prescription prescription) {
        prescriptionRepository.save(prescription);
    }

    private Prescription createPrescription(
            Discharge discharge,
            MedicalExaminationRecord medicalExaminationRecord
    ) {
        Prescription prescription = new Prescription();
        prescription.setDischarge(discharge);
        prescription.setMedicalExaminationRecord(medicalExaminationRecord);
        prescription.setPharmacist(null);
        prescription.setPrescriptionItems(new ArrayList<>());
        prescription.setTotalCost(0);
        return prescriptionRepository.save(prescription);
    }
}
