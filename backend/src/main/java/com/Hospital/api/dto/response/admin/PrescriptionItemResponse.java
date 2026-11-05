package com.Hospital.api.dto.response.admin;

import com.Hospital.api.entity.Medicine;
import com.Hospital.api.entity.PrescriptionItem;

import java.util.Optional;
import java.util.UUID;

public record PrescriptionItemResponse(
        UUID prescriptionItemId,
        String medicineName,
        int quantity,
        String dosageInstruction,
        double total
) {
    public static PrescriptionItemResponse from(PrescriptionItem prescriptionItem) {
        Medicine medicine = prescriptionItem.getMedicine();

        return new PrescriptionItemResponse(
                prescriptionItem.getPrescriptionItemId(),
                Optional.ofNullable(medicine).map(Medicine::getMedicineName).orElse(null),
                prescriptionItem.getQuantity(),
                prescriptionItem.getDosageInstruction(),
                Optional.ofNullable(prescriptionItem.getTotalCost()).map(java.math.BigDecimal::doubleValue).orElse(0.0)
        );
    }
}