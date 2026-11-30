package com.Hospital.api.modules.examination.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.examination.service.IIcd10Services;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/icd10")
@PreAuthorize("hasAnyRole('ROLE_DOCTOR', 'ROLE_HEAD_DOCTOR', 'ROLE_NURSE', 'ROLE_HEAD_NURSE')")
public class Icd10Controller {
    private final IIcd10Services icd10Services;

    public Icd10Controller(IIcd10Services icd10Services) {
        this.icd10Services = icd10Services;
    }

    @GetMapping
    public ResponseEntity<?> search(
            @RequestParam(name = "q", defaultValue = "") String query,
            @RequestParam(name = "limit", defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok("Success", icd10Services.search(query, limit)));
    }
}
