package com.Hospital.api.modules.pharmacy.service.impl;

import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.pharmacy.dto.request.AddMedicineRequest;
import com.Hospital.api.modules.pharmacy.dto.response.PrescriptionItemResponse;
import com.Hospital.api.modules.pharmacy.entity.Medicine;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.pharmacy.entity.PrescriptionItem;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.pharmacy.repository.MedicineRepository;
import com.Hospital.api.modules.pharmacy.repository.PrescriptionItemRepository;
import com.Hospital.api.modules.pharmacy.service.IPrescriptionItemServices;
import com.Hospital.api.modules.pharmacy.service.IPrescriptionServices;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class PrescriptionItemServicesImpl implements IPrescriptionItemServices {
    private final IPrescriptionServices prescriptionServices;
    private final PrescriptionItemRepository prescriptionItemRepository;
    private final MedicineRepository medicineRepository;

    public PrescriptionItemServicesImpl(
            IPrescriptionServices prescriptionServices,
            PrescriptionItemRepository prescriptionItemRepository,
            MedicineRepository medicineRepository
    ) {
        this.prescriptionServices = prescriptionServices;
        this.prescriptionItemRepository = prescriptionItemRepository;
        this.medicineRepository = medicineRepository;
    }

    @Override
    @Transactional
    public List<PrescriptionItemResponse> addMedicineToPrescription(
            Prescription prescription,
            AddMedicineRequest request
    ) {
        requireNotDispensed(prescription);
        Medicine medicine = medicineRepository.findById(request.medicineId())
                .orElseThrow(() -> new NotFoundException("Medicine not found"));
        if (medicine.isDeleted()) {
            throw new BadRequestException("Medicine is deleted");
        }

        // A medicine appears at most once: re-adding replaces the earlier item.
        for (PrescriptionItem existing : prescriptionItemRepository
                .findByPrescriptionAndDeletedIsFalse(prescription)) {
            if (existing.getMedicine().getMedicineId() == medicine.getMedicineId()) {
                existing.setDeleted(true);
                prescriptionItemRepository.save(existing);
            }
        }

        PrescriptionItem item = new PrescriptionItem();
        item.setPrescription(prescription);
        item.setPrescriptionCode(prescription.getPrescriptionCode());
        item.setMedicine(medicine);
        BigDecimal price = BigDecimal.valueOf(medicine.getPrice());
        item.setPrice(price);
        item.setQuantity(request.quantity());
        item.setTotalCost(price.multiply(BigDecimal.valueOf(request.quantity())));
        item.setTimesPerDay(request.timesPerDay());
        item.setDays(request.days());
        item.setQuantityPerTime(request.quantityPerTime());
        item.setMorning(request.morning());
        item.setNoon(request.noon());
        item.setAfternoon(request.afternoon());
        item.setEvening(request.evening());
        item.setDosageInstruction(request.note());
        prescriptionItemRepository.save(item);

        return refreshTotalAndList(prescription);
    }

    @Override
    public List<PrescriptionItemResponse> getMedicinesByPrescription(Prescription prescription) {
        return toResponses(prescriptionItemRepository.findByPrescriptionAndDeletedIsFalse(prescription));
    }

    @Override
    @Transactional
    public List<PrescriptionItemResponse> deleteMedicineFromPrescription(
            Prescription prescription,
            UUID prescriptionItemId
    ) {
        requireNotDispensed(prescription);
        PrescriptionItem item = prescriptionItemRepository
                .findByPrescriptionAndPrescriptionItemIdAndDeletedIsFalse(prescription, prescriptionItemId)
                .orElseThrow(() -> new NotFoundException("Prescription item not found"));
        item.setDeleted(true);
        prescriptionItemRepository.save(item);

        return refreshTotalAndList(prescription);
    }

    private static void requireNotDispensed(Prescription prescription) {
        if (prescription.getPharmacist() != null) {
            throw new BadRequestException("Prescription has been dispensed");
        }
        // The paid amount is not rechecked, so a paid prescription can no longer change
        if (prescription.getTransaction() != null
                && prescription.getTransaction().getStatus() == TransactionStatus.SUCCESS) {
            throw new BadRequestException("Prescription has been paid and can no longer be edited", 10075);
        }
    }

    /** Recomputes the prescription total from its live items, so it cannot drift. */
    private List<PrescriptionItemResponse> refreshTotalAndList(Prescription prescription) {
        List<PrescriptionItem> items = prescriptionItemRepository.findByPrescriptionAndDeletedIsFalse(prescription);
        BigDecimal total = items.stream()
                .map(PrescriptionItem::getTotalCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        prescription.setTotalCost(total.doubleValue());
        prescriptionServices.savePrescription(prescription);
        return toResponses(items);
    }

    private List<PrescriptionItemResponse> toResponses(List<PrescriptionItem> items) {
        return items.stream().map(PrescriptionItemResponse::from).toList();
    }
}
