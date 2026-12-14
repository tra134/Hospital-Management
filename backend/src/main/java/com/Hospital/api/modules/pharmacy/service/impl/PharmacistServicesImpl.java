package com.Hospital.api.modules.pharmacy.service.impl;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.examination.constant.MedicalExamState;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.pharmacy.dto.response.PharmacistPrescriptionResponse;
import com.Hospital.api.modules.pharmacy.entity.Medicine;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.pharmacy.entity.PrescriptionItem;
import com.Hospital.api.modules.pharmacy.repository.MedicineRepository;
import com.Hospital.api.modules.pharmacy.repository.PrescriptionItemRepository;
import com.Hospital.api.modules.pharmacy.repository.PrescriptionRepository;
import com.Hospital.api.modules.pharmacy.service.IPharmacistServices;
import com.Hospital.api.modules.staff.entity.Pharmacist;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class PharmacistServicesImpl implements IPharmacistServices {
    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionItemRepository prescriptionItemRepository;
    private final MedicineRepository medicineRepository;
    private final IAccountServices accountServices;

    public PharmacistServicesImpl(
            PrescriptionRepository prescriptionRepository,
            PrescriptionItemRepository prescriptionItemRepository,
            MedicineRepository medicineRepository,
            IAccountServices accountServices
    ) {
        this.prescriptionRepository = prescriptionRepository;
        this.prescriptionItemRepository = prescriptionItemRepository;
        this.medicineRepository = medicineRepository;
        this.accountServices = accountServices;
    }

    @Override
    @Transactional(readOnly = true)
    public PaginationResponse<PharmacistPrescriptionResponse> getPendingPrescriptions(int page, int limit) {
        int safePage = Math.max(page - 1, 0);
        int safeLimit = Math.max(limit, 1);
        Page<Prescription> result = prescriptionRepository.findPendingForDispense(
                MedicalExamState.DONE, PageRequest.of(safePage, safeLimit));

        return PaginationResponse.<PharmacistPrescriptionResponse>builder()
                .totalPages(result.getTotalPages())
                .totalItems((int) result.getTotalElements())
                .page(safePage + 1)
                .limit(safeLimit)
                .items(result.getContent().stream().map(this::toResponse).toList())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PharmacistPrescriptionResponse getPrescription(UUID prescriptionId) {
        return toResponse(findPrescription(prescriptionId));
    }

    @Override
    @Transactional
    public PharmacistPrescriptionResponse dispensePrescription(String authorization, UUID prescriptionId) {
        Pharmacist pharmacist = findPharmacistByToken(authorization);
        // Locked until commit: a second pharmacist waits here, then sees it has been dispensed.
        Prescription prescription = prescriptionRepository.findByIdForUpdate(prescriptionId)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new NotFoundException("Prescription not found"));

        if (prescription.getPharmacist() != null) {
            throw new BadRequestException("Prescription has been dispensed");
        }
        MedicalExaminationRecord record = prescription.getMedicalExaminationRecord();
        if (record != null && record.getState() != MedicalExamState.DONE) {
            throw new BadRequestException("Medical examination is not completed");
        }
        // An outpatient prescription is paid at the cashier (or online) before the medicine is given
        if (record != null && prescription.getTotalCost() > 0
                && (prescription.getTransaction() == null
                || prescription.getTransaction().getStatus() != TransactionStatus.SUCCESS)) {
            throw new BadRequestException("Prescription has not been paid");
        }
        List<PrescriptionItem> items = prescriptionItemRepository.findByPrescriptionAndDeletedIsFalse(prescription);
        if (items.isEmpty()) {
            throw new BadRequestException("Prescription has no medicine");
        }

        // Lock each medicine row in id order (no deadlock between two dispenses) and total the
        // quantity per medicine, so one medicine on two lines is checked against its whole demand.
        Map<Integer, Integer> needed = new TreeMap<>();
        for (PrescriptionItem item : items) {
            needed.merge(item.getMedicine().getMedicineId(), item.getQuantity(), Integer::sum);
        }
        Map<Integer, Medicine> locked = new HashMap<>();
        for (Integer medicineId : needed.keySet()) {
            locked.put(medicineId, medicineRepository.findByIdForUpdate(medicineId)
                    .orElseThrow(() -> new NotFoundException("Medicine not found")));
        }

        // Check every medicine first, so a shortage leaves no stock half-updated.
        for (Map.Entry<Integer, Integer> entry : needed.entrySet()) {
            Medicine medicine = locked.get(entry.getKey());
            if (medicine.getQuantity() < entry.getValue()) {
                throw new BadRequestException("Not enough stock for " + medicine.getMedicineName());
            }
        }
        for (Map.Entry<Integer, Integer> entry : needed.entrySet()) {
            Medicine medicine = locked.get(entry.getKey());
            medicine.setQuantity(medicine.getQuantity() - entry.getValue());
            medicineRepository.save(medicine);
        }

        prescription.setPharmacist(pharmacist);
        prescriptionRepository.save(prescription);
        return PharmacistPrescriptionResponse.from(prescription, items);
    }

    private PharmacistPrescriptionResponse toResponse(Prescription prescription) {
        return PharmacistPrescriptionResponse.from(
                prescription, prescriptionItemRepository.findByPrescriptionAndDeletedIsFalse(prescription));
    }

    private Prescription findPrescription(UUID prescriptionId) {
        Prescription prescription = prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new NotFoundException("Prescription not found"));
        if (prescription.isDeleted()) {
            throw new NotFoundException("Prescription not found");
        }
        return prescription;
    }

    private Pharmacist findPharmacistByToken(String authorization) {
        Account account = accountServices.findAccountByToken(authorization);
        if (!(account.getStaff() instanceof Pharmacist pharmacist)) {
            throw new NotFoundException("Pharmacist not found");
        }
        return pharmacist;
    }
}
