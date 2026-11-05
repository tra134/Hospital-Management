package com.Hospital.api.modules.organization.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.organization.service.IDepartmentServices;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {
    private final IDepartmentServices departmentServices;

    public DepartmentController(IDepartmentServices departmentServices) {
        this.departmentServices = departmentServices;
    }

    @GetMapping
    public ResponseEntity<?> getAllDepartments() {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get all departments successfully",
                departmentServices.getAllDepartments()));
    }
}
