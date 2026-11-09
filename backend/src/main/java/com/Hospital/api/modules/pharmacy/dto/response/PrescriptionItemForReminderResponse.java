package com.Hospital.api.modules.pharmacy.dto.response;

import com.Hospital.api.modules.pharmacy.constant.MedicineUnit;
import com.Hospital.api.modules.pharmacy.entity.Medicine;
import com.Hospital.api.modules.pharmacy.entity.PrescriptionItem;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public record PrescriptionItemForReminderResponse(
        UUID prescriptionItemId,
        String medicineName,
        MedicineUnit medicineUnit,
        int quantity,
        int timesPerDay,
        int days,
        BigDecimal quantityPerTime,
        boolean morning,
        boolean noon,
        boolean afternoon,
        boolean evening,
        String dosageInstruction,
        MedicineReminderDetailsResponse medicineReminder
) {
    public static PrescriptionItemForReminderResponse from(
            PrescriptionItem item,
            MedicineReminderDetailsResponse medicineReminder
    ) {
        Medicine medicine = item.getMedicine();

        return new PrescriptionItemForReminderResponse(
                item.getPrescriptionItemId(),
                Optional.ofNullable(medicine).map(Medicine::getMedicineName).orElse(null),
                Optional.ofNullable(medicine).map(Medicine::getUnit).orElse(null),
                item.getQuantity(),
                item.getTimesPerDay(),
                item.getDays(),
                item.getQuantityPerTime(),
                item.isMorning(),
                item.isNoon(),
                item.isAfternoon(),
                item.isEvening(),
                item.getDosageInstruction(),
                medicineReminder
        );
    }
}
