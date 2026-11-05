package com.Hospital.api.services.impl;

import com.Hospital.api.dto.request.admin.CreateMedicineRequest;
import com.Hospital.api.dto.response.admin.FilteredMedicinesResponse;
import com.Hospital.api.entity.Medicine;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.repository.MedicineRepository;
import com.Hospital.api.services.IMedicineServices;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MedicineServicesImpl implements IMedicineServices {
    private final MedicineRepository medicineRepository;

    public MedicineServicesImpl(MedicineRepository medicineRepository) {
        this.medicineRepository = medicineRepository;
    }

    @Override
    public Medicine createMedicine(CreateMedicineRequest request) {
        Medicine medicine = new Medicine();
        applyRequest(medicine, request);
        medicine.setDeleted(false);
        return medicineRepository.save(medicine);
    }

    @Override
    public Medicine updateMedicine(int medicineId, CreateMedicineRequest request) {
        Medicine medicine = findMedicineById(medicineId);
        applyRequest(medicine, request);
        return medicineRepository.save(medicine);
    }

    @Override
    public boolean deleteMedicine(int medicineId) {
        Medicine medicine = findMedicineById(medicineId);
        medicine.setDeleted(true);
        medicineRepository.save(medicine);
        return true;
    }

    @Override
    public Medicine restoreMedicine(int medicineId) {
        Medicine medicine = findMedicineById(medicineId);
        medicine.setDeleted(false);
        return medicineRepository.save(medicine);
    }

    @Override
    public FilteredMedicinesResponse getPaginationFilteredMedicines(
            String search,
            int page,
            int limit
    ) {
        Page<Medicine> result = medicineRepository.findByMedicineNameContainingIgnoreCase(
                search == null ? "" : search,
                PageRequest.of(Math.max(page, 0), Math.max(limit, 1), Sort.by("medicineName"))
        );
        return new FilteredMedicinesResponse(
                result.getContent(),
                result.getTotalElements(),
                page,
                limit
        );
    }

    @Override
    public Medicine findMedicineById(int medicineId) {
        return medicineRepository.findById(medicineId)
                .orElseThrow(() -> new NotFoundException("Medicine not found"));
    }

    @Override
    public List<Medicine> getMedicines(String query, int limit) {
        return medicineRepository
                .findByMedicineNameContainingIgnoreCaseAndDeletedIsFalse(
                        query == null ? "" : query,
                        PageRequest.of(0, Math.max(limit, 1))
                )
                .getContent();
    }

    private void applyRequest(Medicine medicine, CreateMedicineRequest request) {
        medicine.setMedicineName(request.medicineName());
        medicine.setPrice(request.price());
        medicine.setQuantity(request.quantity());
        medicine.setUnit(request.unit());
    }
}
