package com.Hospital.api.modules.pharmacy.dto.response;

import com.Hospital.api.modules.pharmacy.entity.MedicineReminder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record MedicineReminderDetailsResponse(
        UUID medicineReminderId,
        LocalDate startDate,
        LocalDate endDate,
        float amount,
        float remainingAmount,
        Instant createdAt,
        Instant updatedAt,
        boolean deleted,
        List<MedicineDetailsIndexTime> indexTimes
) {
    public static MedicineReminderDetailsResponse from(
            MedicineReminder medicineReminder,
            List<MedicineDetailsIndexTime> indexTimes
    ) {
        return new MedicineReminderDetailsResponse(
                medicineReminder.getMedicineReminderId(),
                medicineReminder.getStartDate(),
                medicineReminder.getEndDate(),
                medicineReminder.getAmount(),
                medicineReminder.getRemainingAmount(),
                medicineReminder.getCreatedAt(),
                medicineReminder.getUpdatedAt(),
                medicineReminder.isDeleted(),
                indexTimes
        );
    }
}
