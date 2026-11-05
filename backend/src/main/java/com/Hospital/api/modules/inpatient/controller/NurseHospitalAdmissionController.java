package com.Hospital.api.modules.inpatient.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.inpatient.dto.request.UpdateRoomHospitalAdmissionRequest;
import com.Hospital.api.modules.inpatient.service.IHospitalAdmissionServices;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.service.IRoomServices;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/nurse/hospital-admissions")
@PreAuthorize("hasRole('NURSE') or hasRole('HEAD_NURSE')")
public class NurseHospitalAdmissionController {
    private final IHospitalAdmissionServices hospitalAdmissionServices;
    private final IRoomServices roomServices;

    public NurseHospitalAdmissionController(IHospitalAdmissionServices hospitalAdmissionServices, IRoomServices roomServices) {
        this.hospitalAdmissionServices = hospitalAdmissionServices;
        this.roomServices = roomServices;
    }

    @GetMapping("/room-statistics")
    public ResponseEntity<?> getRoomStatistics(
            @RequestHeader("Authorization") String authorization
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get room statistics successfully",
                roomServices.getRoomStatistic(authorization)));
    }

    @GetMapping("/treatment-rooms")
    public ResponseEntity<?> getTreatmentRooms(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(name = "roomType", defaultValue = "TREATMENT_ROOM_STANDARD") RoomType roomType
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get treatment rooms successfully",
                roomServices.getTreatmentRoomDetails(authorization, roomType)));
    }

    @PostMapping
    public ResponseEntity<?> updateRoomHospitalAdmission(
            @RequestHeader("Authorization") String authorization,
            @RequestBody @Valid UpdateRoomHospitalAdmissionRequest request
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Update room hospital admission successfully",
                hospitalAdmissionServices.updateRoomHospitalAdmission(authorization, request)));
    }

    @GetMapping("/{hospitalAdmissionCode}")
    public ResponseEntity<?> getHospitalAdmissionDetails(
            @RequestHeader("Authorization") String authorization,
            @PathVariable String hospitalAdmissionCode
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get hospital admission details successfully",
                hospitalAdmissionServices.getHospitalAdmissionDetailsRequest(authorization, hospitalAdmissionCode)));
    }
}
