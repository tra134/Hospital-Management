package com.Hospital.api.modules.pharmacy.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.pharmacy.dto.request.CreateMedicineRequest;
import com.Hospital.api.modules.pharmacy.service.IMedicineServices;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/medicines")
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class MedicineAdminController {
    private final IMedicineServices medicineServices;

    public MedicineAdminController(IMedicineServices medicineServices) {
        this.medicineServices = medicineServices;
    }

    @PostMapping
    public ResponseEntity<?> createMedicine(@RequestBody @Valid CreateMedicineRequest request) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create medicine successfully", medicineServices.createMedicine(request)));
    }

    @GetMapping("/filtered")
    public ResponseEntity<?> getPaginationMedicine(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get filtered pagination medicines successfully",
                medicineServices.getPaginationFilteredMedicines(search, page, limit)));
    }

    @PutMapping("/{medicineId}")
    public ResponseEntity<?> updateMedicine(
            @PathVariable int medicineId,
            @RequestBody @Valid CreateMedicineRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Update medicine successfully", medicineServices.updateMedicine(medicineId, request)));
    }

    @DeleteMapping("/{medicineId}")
    public ResponseEntity<?> deleteMedicine(@PathVariable int medicineId) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Delete medicine successfully", medicineServices.deleteMedicine(medicineId)));
    }

    @PutMapping("/{medicineId}/restore")
    public ResponseEntity<?> restoreMedicine(@PathVariable int medicineId) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Restore medicine successfully", medicineServices.restoreMedicine(medicineId)));
    }
}
