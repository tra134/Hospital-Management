package com.Hospital.api.modules.address.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.address.dto.request.CreateDistrictRequest;
import com.Hospital.api.modules.address.dto.request.CreateProvinceRequest;
import com.Hospital.api.modules.address.dto.request.CreateWardRequest;
import com.Hospital.api.modules.address.service.IAddressServices;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/addresses")
@PreAuthorize("hasRole('ROLE_ADMIN')")
public class AddressAdminController {
    private final IAddressServices addressServices;

    public AddressAdminController(IAddressServices addressServices) {
        this.addressServices = addressServices;
    }

    @PostMapping("/provinces")
    public ResponseEntity<?> createProvince(@RequestBody @Valid CreateProvinceRequest request) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create province successfully", addressServices.createProvince(request)));
    }

    @PostMapping("/districts")
    public ResponseEntity<?> createDistrict(
            @RequestBody @Valid CreateDistrictRequest request,
            @RequestParam(name = "provinceId") int provinceId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create district successfully",
                addressServices.createDistrict(provinceId, request.districtName())));
    }

    @PostMapping("/wards")
    public ResponseEntity<?> createWard(
            @RequestBody @Valid CreateWardRequest request,
            @RequestParam(name = "districtId") int districtId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Create ward successfully",
                addressServices.createWard(districtId, request.wardName())));
    }
}
