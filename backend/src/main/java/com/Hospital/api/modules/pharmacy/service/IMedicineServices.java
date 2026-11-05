package com.Hospital.api.modules.pharmacy.service;

import com.Hospital.api.modules.pharmacy.dto.request.CreateMedicineRequest;
import com.Hospital.api.modules.pharmacy.dto.response.FilteredMedicinesResponse;
import com.Hospital.api.modules.pharmacy.entity.Medicine;

import java.util.List;

public interface IMedicineServices {
    Medicine createMedicine(CreateMedicineRequest request);

    Medicine updateMedicine(int medicineId, CreateMedicineRequest request);

    boolean deleteMedicine(int medicineId);

    Medicine restoreMedicine(int medicineId);

    FilteredMedicinesResponse getPaginationFilteredMedicines(String search, int page, int limit);

    Medicine findMedicineById(int medicineId);

    List<Medicine> getMedicines(String query, int limit);
}
