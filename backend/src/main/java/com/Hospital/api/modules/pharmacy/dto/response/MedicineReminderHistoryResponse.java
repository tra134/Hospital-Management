package com.Hospital.api.modules.pharmacy.dto.response;

import java.util.List;

public record MedicineReminderHistoryResponse(
        String patientProfileId,
        String fullName,
        List<PrescriptionItemForReminderResponse> usingPrescriptionItems,
        List<PrescriptionItemForReminderResponse> usedPrescriptionItems
) {}
