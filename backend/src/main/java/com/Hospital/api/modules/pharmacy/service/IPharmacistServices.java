package com.Hospital.api.modules.pharmacy.service;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.pharmacy.dto.response.PharmacistPrescriptionResponse;

import java.util.UUID;

public interface IPharmacistServices {
    PaginationResponse<PharmacistPrescriptionResponse> getPendingPrescriptions(int page, int limit);

    PharmacistPrescriptionResponse getPrescription(UUID prescriptionId);

    PharmacistPrescriptionResponse dispensePrescription(String authorization, UUID prescriptionId);
}
