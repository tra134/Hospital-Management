package com.Hospital.api.services;

import com.Hospital.api.entity.Discharge;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.entity.Prescription;

public interface IPrescriptionServices {
    Prescription getPrescription(Discharge discharge);

    Prescription getPrescription(MedicalExaminationRecord medicalExaminationRecord);

    void savePrescription(Prescription prescription);
}
