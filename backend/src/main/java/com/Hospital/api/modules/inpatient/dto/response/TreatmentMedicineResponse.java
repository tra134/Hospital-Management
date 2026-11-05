package com.Hospital.api.modules.inpatient.dto.response;

import com.Hospital.api.modules.pharmacy.constant.MedicineUnit;
import com.Hospital.api.modules.pharmacy.entity.Medicine;
import com.Hospital.api.modules.inpatient.entity.TreatmentMedicine;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TreatmentMedicineResponse(
        UUID treatmentMedicineId,
        Integer medicineId,
        String medicineName,
        MedicineUnit unit,
        BigDecimal quantityPerTime,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal totalAmount,
        String note,
        boolean morning,
        boolean afternoon,
        boolean evening,
        boolean night,
        boolean deleteFromTomorrow,
        LocalDate usageDate
) {
    public static TreatmentMedicineResponse from(TreatmentMedicine treatmentMedicine) {
        Medicine medicine = treatmentMedicine.getMedicine();

        return new TreatmentMedicineResponse(
                treatmentMedicine.getTreatmentMedicineId(),
                medicine != null ? medicine.getMedicineId() : null,
                treatmentMedicine.getMedicineName(),
                treatmentMedicine.getUnit(),
                treatmentMedicine.getQuantityPerTime(),
                treatmentMedicine.getQuantity(),
                treatmentMedicine.getUnitPrice(),
                treatmentMedicine.getTotalAmount(),
                treatmentMedicine.getNote(),
                treatmentMedicine.isMorning(),
                treatmentMedicine.isAfternoon(),
                treatmentMedicine.isEvening(),
                treatmentMedicine.isNight(),
                treatmentMedicine.isDeleteFromTomorrow(),
                treatmentMedicine.getUsageDate()
        );
    }
}