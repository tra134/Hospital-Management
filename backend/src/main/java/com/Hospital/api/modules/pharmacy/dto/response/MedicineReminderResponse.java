package com.Hospital.api.modules.pharmacy.dto.response;

import com.Hospital.api.modules.pharmacy.constant.MedicineUnit;
import com.Hospital.api.modules.pharmacy.entity.MedicineReminderDetail;

import java.time.LocalDateTime;
import java.util.UUID;

public record MedicineReminderResponse(
        UUID medicineReminderId,
        UUID medicineReminderDetailId,
        String fullName,
        LocalDateTime reminderTime,
        String medicineName,
        MedicineUnit medicineUnit,
        float amount,
        float remainingAmount,
        boolean used,
        boolean ignore
) {
    public static MedicineReminderResponse from(MedicineReminderDetail detail) {
        return new MedicineReminderResponse(
                detail.getMedicineReminder().getMedicineReminderId(),
                detail.getMedicineReminderDetailId(),
                detail.getFullName(),
                detail.getReminderTime(),
                detail.getMedicineName(),
                detail.getMedicineUnit(),
                detail.getAmount(),
                detail.getMedicineReminder().getRemainingAmount(),
                detail.isUsed(),
                detail.isIgnore()
        );
    }
}
