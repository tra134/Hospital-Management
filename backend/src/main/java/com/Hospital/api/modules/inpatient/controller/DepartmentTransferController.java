package com.Hospital.api.modules.inpatient.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.inpatient.constant.DepartmentTransferState;
import com.Hospital.api.modules.inpatient.dto.request.AcceptDepartmentTransferRequest;
import com.Hospital.api.modules.inpatient.dto.request.CreateDepartmentTransferRequest;
import com.Hospital.api.modules.inpatient.dto.request.RejectDepartmentTransferRequest;
import com.Hospital.api.modules.inpatient.service.IDepartmentTransferServices;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Moving an inpatient between departments. The department of the caller is checked in the service,
 * the role here: doctors ask, head doctors and head nurses answer.
 */
@RestController
@RequestMapping("/api/department-transfers")
public class DepartmentTransferController {
    private final IDepartmentTransferServices transferServices;

    public DepartmentTransferController(IDepartmentTransferServices transferServices) {
        this.transferServices = transferServices;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'HEAD_DOCTOR')")
    public ResponseEntity<?> requestTransfer(
            @RequestHeader("Authorization") String authorization,
            @RequestBody @Valid CreateDepartmentTransferRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Request department transfer successfully",
                transferServices.requestTransfer(authorization, request)));
    }

    @PutMapping("/{departmentTransferId}/accept")
    @PreAuthorize("hasAnyRole('HEAD_DOCTOR', 'HEAD_NURSE')")
    public ResponseEntity<?> acceptTransfer(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("departmentTransferId") UUID departmentTransferId,
            @RequestBody @Valid AcceptDepartmentTransferRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Accept department transfer successfully",
                transferServices.acceptTransfer(authorization, departmentTransferId, request)));
    }

    @PutMapping("/{departmentTransferId}/reject")
    @PreAuthorize("hasAnyRole('HEAD_DOCTOR', 'HEAD_NURSE')")
    public ResponseEntity<?> rejectTransfer(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("departmentTransferId") UUID departmentTransferId,
            @RequestBody @Valid RejectDepartmentTransferRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Reject department transfer successfully",
                transferServices.rejectTransfer(authorization, departmentTransferId, request)));
    }

    @GetMapping("/incoming")
    @PreAuthorize("hasAnyRole('DOCTOR', 'HEAD_DOCTOR', 'NURSE', 'HEAD_NURSE')")
    public ResponseEntity<?> getIncomingTransfers(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(name = "state", required = false) DepartmentTransferState state,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "limit", defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get incoming department transfers successfully",
                transferServices.getIncomingTransfers(authorization, state, page, limit)));
    }

    @GetMapping("/outgoing")
    @PreAuthorize("hasAnyRole('DOCTOR', 'HEAD_DOCTOR', 'NURSE', 'HEAD_NURSE')")
    public ResponseEntity<?> getOutgoingTransfers(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(name = "state", required = false) DepartmentTransferState state,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "limit", defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get outgoing department transfers successfully",
                transferServices.getOutgoingTransfers(authorization, state, page, limit)));
    }

    @GetMapping("/admission/{hospitalAdmissionId}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'HEAD_DOCTOR', 'NURSE', 'HEAD_NURSE')")
    public ResponseEntity<?> getTransferHistory(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("hospitalAdmissionId") UUID hospitalAdmissionId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get department transfer history successfully",
                transferServices.getTransferHistory(authorization, hospitalAdmissionId)));
    }
}
