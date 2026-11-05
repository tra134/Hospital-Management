package com.Hospital.api.modules.pharmacy.service;

import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.pharmacy.entity.Prescription;

public interface IPrescriptionServices {
    Prescription getPrescription(Discharge discharge);

    Prescription getPrescription(MedicalExaminationRecord medicalExaminationRecord);

    void savePrescription(Prescription prescription);
}
