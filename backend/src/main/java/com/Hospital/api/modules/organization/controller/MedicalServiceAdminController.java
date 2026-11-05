package com.Hospital.api.modules.organization.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.organization.constant.ServiceType;
import com.Hospital.api.modules.organization.dto.request.CreateServicesRequest;
import com.Hospital.api.modules.organization.dto.request.UpdateServiceRequest;
import com.Hospital.api.modules.organization.service.IMedicalServiceServices;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin/services")
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class MedicalServiceAdminController {
    private final IMedicalServiceServices serviceServices;

    public MedicalServiceAdminController(IMedicalServiceServices serviceServices) {
        this.serviceServices = serviceServices;
    }

    @PostMapping
    public ResponseEntity<?> createService(
            @RequestBody @Valid CreateServicesRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Service created successfully",
                serviceServices.createService(request)));
    }

    @GetMapping("/filtered")
    public ResponseEntity<?> getPaginationServices(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int limit,
            @RequestParam(defaultValue = "MedicalExamination, MedicalTest") List<ServiceType> serviceTypes
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get filtered services pagination successfully",
                serviceServices.getPaginationFilteredServices(search, page, limit, serviceTypes)));
    }

    @GetMapping("/active-tests")
    public ResponseEntity<?> getAllActiveMedicalTest() {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get all active medical tests successfully",
                serviceServices.getAllActiveTests()));
    }

    @GetMapping("/{serviceId}")
    public ResponseEntity<?> getServiceById(
            @PathVariable int serviceId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get medical service by id successfully",
                serviceServices.getMedicalServiceById(serviceId)));
    }

    @DeleteMapping("/{serviceId}")
    public ResponseEntity<?> deleteService(
            @PathVariable int serviceId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Service deleted successfully",
                serviceServices.deleteService(serviceId)));
    }

    @PutMapping("/{serviceId}/restore")
    public ResponseEntity<?> restoreService(
            @PathVariable int serviceId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Service restored successfully",
                serviceServices.restoreService(serviceId)));
    }

    @PutMapping("/{serviceId}")
    public ResponseEntity<?> updateService(
            @PathVariable int serviceId,
            @RequestBody @Valid UpdateServiceRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Service updated successfully",
                serviceServices.updateMedicalService(serviceId, request)));
    }
}
