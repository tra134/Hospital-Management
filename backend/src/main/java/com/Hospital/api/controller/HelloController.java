package com.Hospital.api.controller;


import com.Hospital.api.services.IRoomServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {
    private final IRoomServices roomServices;

    public RoomController(IRoomServices roomServices) {
        this.roomServices = roomServices;
    }

    @PostMapping("/laboratory/reset")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> resetLaboratoryRoom() {
        roomServices.resetLaboratoryRoom();
        return ResponseEntity.ok("Laboratory room reset successfully");
    }
}