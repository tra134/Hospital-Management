package com.Hospital.api.services;

import com.Hospital.api.dto.request.doctor.AddMedicineRequest;
import com.Hospital.api.dto.response.admin.PrescriptionItemResponse;
import com.Hospital.api.entity.Prescription;

import java.util.List;
import java.util.UUID;

public interface IPrescriptionItemServices {
    List<PrescriptionItemResponse> addMedicineToPrescription(
            Prescription prescription,
            AddMedicineRequest request
    );

    List<PrescriptionItemResponse> getMedicinesByPrescription(Prescription prescription);

    List<PrescriptionItemResponse> deleteMedicineFromPrescription(
            Prescription prescription,
            UUID prescriptionItemId
    );
}
