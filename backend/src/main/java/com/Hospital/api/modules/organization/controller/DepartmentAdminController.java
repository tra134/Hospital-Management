package com.Hospital.api.modules.organization.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.organization.dto.request.CreateDepartmentRequest;
import com.Hospital.api.modules.organization.dto.request.UpdateDepartmentRequest;
import com.Hospital.api.modules.organization.service.IDepartmentServices;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/departments")
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class DepartmentAdminController {
    private final IDepartmentServices departmentServices;

    public DepartmentAdminController(IDepartmentServices departmentServices) {
        this.departmentServices = departmentServices;
    }

    @PostMapping
    public ResponseEntity<?> createDepartment(
            @RequestBody @Valid CreateDepartmentRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Department created successfully",
                departmentServices.createDepartment(request)));
    }

    @GetMapping
    public ResponseEntity<?> getAllDepartments() {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get all departments successfully",
                departmentServices.getAllDepartments()));
    }

    @GetMapping("/active-departments")
    public ResponseEntity<?> getAllActiveDepartments() {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get all active departments successfully",
                departmentServices.getAllActiveDepartments()));
    }

    @GetMapping("/filtered")
    public ResponseEntity<?> getFilteredDepartmentsPagination(
            @RequestParam(name = "search", required = false, defaultValue = "") String search,
            @RequestParam(name = "page", required = false, defaultValue = "0") int page,
            @RequestParam(name = "limit", required = false, defaultValue = "5") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get filtered departments pagination successfully",
                departmentServices.getPaginationFilteredDepartments(search, page, limit)));
    }

    @GetMapping("/without-services")
    public ResponseEntity<?> getDepartmentsWithoutServices() {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get departments without services successfully",
                departmentServices.getDepartmentsWithoutServices()));
    }

    @GetMapping("/{departmentId}")
    public ResponseEntity<?> getDepartmentById(
            @PathVariable int departmentId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get department by id successfully",
                departmentServices.getDepartmentResponseById(departmentId)));
    }

    @GetMapping("/{departmentId}/doctors")
    public ResponseEntity<?> getDoctorsDepartment(
            @PathVariable int departmentId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get doctors by department id successfully",
                departmentServices.getActiveDoctorsDepartment(departmentId)));
    }

    @GetMapping("/{departmentId}/nurses")
    public ResponseEntity<?> getNursesDepartment(
            @PathVariable int departmentId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get nurses by department id successfully",
                departmentServices.getActiveNursesDepartment(departmentId)));
    }

    @DeleteMapping("/{departmentId}")
    public ResponseEntity<?> deleteDepartment(
            @PathVariable int departmentId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Department deleted successfully",
                departmentServices.deleteDepartment(departmentId)));
    }

    @DeleteMapping("/{departmentId}/doctors/{doctorId}")
    public ResponseEntity<?> deleteDoctorDepartment(
            @PathVariable int departmentId,
            @PathVariable UUID doctorId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Delete doctor from department successfully",
                departmentServices.removeDoctorDepartment(departmentId, doctorId)));
    }

    @DeleteMapping("/{departmentId}/nurses/{nurseId}")
    public ResponseEntity<?> deleteNurseDepartment(
            @PathVariable int departmentId,
            @PathVariable UUID nurseId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Delete nurse from department successfully",
                departmentServices.removeNurseDepartment(departmentId, nurseId)));
    }

    @PutMapping("/{departmentId}")
    public ResponseEntity<?> updateDepartment(
            @PathVariable int departmentId,
            @RequestBody @Valid UpdateDepartmentRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Department updated successfully",
                departmentServices.updateDepartment(departmentId, request)));
    }

    @PutMapping("/{departmentId}/restore")
    public ResponseEntity<?> restoreDepartment(
            @PathVariable int departmentId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Department restored successfully",
                departmentServices.restoreDepartment(departmentId)));
    }

    @PutMapping("/{departmentId}/doctors/{doctorId}")
    public ResponseEntity<?> addDoctorDepartment(
            @PathVariable int departmentId,
            @PathVariable UUID doctorId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Add doctor to department successfully",
                departmentServices.addDoctorDepartment(departmentId, doctorId)));
    }

    @PutMapping("/{departmentId}/nurses/{nurseId}")
    public ResponseEntity<?> addNurseDepartment(
            @PathVariable int departmentId,
            @PathVariable UUID nurseId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Add nurse to department successfully",
                departmentServices.addNurseDepartment(departmentId, nurseId)));
    }
}
