package com.Hospital.api.modules.address.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.address.service.INationServices;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/nations")
public class NationController {
    private final INationServices nationServices;

    public NationController(INationServices nationServices) {
        this.nationServices = nationServices;
    }

    @GetMapping
    public ResponseEntity<?> findAll() {
        return ResponseEntity.ok(GeneralResponse.ok("Success", nationServices.findAll()));
    }
}
