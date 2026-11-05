package com.Hospital.api.modules.address.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.address.service.IAddressServices;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/addresses")
public class AddressController {
    private final IAddressServices addressServices;

    public AddressController(IAddressServices addressServices) {
        this.addressServices = addressServices;
    }

    @GetMapping("/provinces")
    public ResponseEntity<?> getAllProvinces() {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get all provinces successfully", addressServices.getAllProvinces()));
    }

    @GetMapping("/districts")
    public ResponseEntity<?> getAllDistricts(@RequestParam(name = "provinceId") int provinceId) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get all districts successfully", addressServices.getAllDistrictsByProvinceId(provinceId)));
    }

    @GetMapping("/wards")
    public ResponseEntity<?> getAllWards(@RequestParam(name = "districtId") int districtId) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get all wards successfully", addressServices.getAllWardsByDistrictId(districtId)));
    }
}
