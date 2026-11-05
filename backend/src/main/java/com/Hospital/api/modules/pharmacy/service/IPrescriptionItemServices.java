package com.Hospital.api.modules.pharmacy.service;

import com.Hospital.api.modules.pharmacy.dto.request.AddMedicineRequest;
import com.Hospital.api.modules.pharmacy.dto.response.PrescriptionItemResponse;
import com.Hospital.api.modules.pharmacy.entity.Prescription;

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
