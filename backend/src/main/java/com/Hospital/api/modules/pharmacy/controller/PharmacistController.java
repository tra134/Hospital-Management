package com.Hospital.api.modules.pharmacy.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.pharmacy.service.IMedicineServices;
import com.Hospital.api.modules.pharmacy.service.IPharmacistServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/pharmacist")
@PreAuthorize("hasRole('ROLE_PHARMACIST')")
public class PharmacistController {
    private final IPharmacistServices pharmacistServices;
    private final IMedicineServices medicineServices;

    public PharmacistController(IPharmacistServices pharmacistServices, IMedicineServices medicineServices) {
        this.pharmacistServices = pharmacistServices;
        this.medicineServices = medicineServices;
    }

    @GetMapping("/prescriptions")
    public ResponseEntity<?> getPendingPrescriptions(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get pending prescriptions successfully",
                pharmacistServices.getPendingPrescriptions(page, limit)));
    }

    @GetMapping("/prescriptions/{prescriptionId}")
    public ResponseEntity<?> getPrescription(@PathVariable UUID prescriptionId) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get prescription successfully",
                pharmacistServices.getPrescription(prescriptionId)));
    }

    @PutMapping("/prescriptions/{prescriptionId}/dispense")
    public ResponseEntity<?> dispensePrescription(
            @RequestHeader("Authorization") String authorization,
            @PathVariable UUID prescriptionId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Dispense prescription successfully",
                pharmacistServices.dispensePrescription(authorization, prescriptionId)));
    }

    @GetMapping("/medicines")
    public ResponseEntity<?> getMedicines(
            @RequestParam(name = "q", defaultValue = "") String query,
            @RequestParam(name = "limit", defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Success", medicineServices.getMedicines(query, limit)));
    }
}
