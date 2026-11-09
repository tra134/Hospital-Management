package com.Hospital.api.modules.pharmacy.dto.response;

import com.Hospital.api.modules.pharmacy.entity.Prescription;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PrescriptionDetailForReminderResponse(
        PrescriptionInfo prescription,
        List<PrescriptionItemForReminderResponse> remindedPrescriptionItems,
        List<PrescriptionItemForReminderResponse> notRemindedPrescriptionItems
) {
    public record PrescriptionInfo(
            UUID prescriptionId,
            String prescriptionCode,
            double totalCost,
            Instant createdAt,
            Instant lastModifiedAt,
            boolean deleted
    ) {
        public static PrescriptionInfo from(Prescription prescription) {
            return new PrescriptionInfo(
                    prescription.getPrescriptionId(),
                    prescription.getPrescriptionCode(),
                    prescription.getTotalCost(),
                    prescription.getCreatedAt(),
                    prescription.getLastModifiedAt(),
                    prescription.isDeleted()
            );
        }
    }
}
