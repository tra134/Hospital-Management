package com.Hospital.api.modules.organization.controller;

import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.dto.request.CreateRoomRequest;
import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.organization.service.IRoomServices;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/rooms")
@PreAuthorize("hasRole('ADMIN')")
public class RoomAdminController {

    private final IRoomServices roomServices;

    public RoomAdminController(IRoomServices roomServices) {
        this.roomServices = roomServices;
    }

    @PostMapping
    public ResponseEntity<?> createRoom(@RequestBody @Valid CreateRoomRequest request) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Create room successfully")
                        .data(roomServices.createRoom(request))
                        .build()
        );
    }

    @GetMapping
    public ResponseEntity<?> getAllRooms() {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get all rooms successfully")
                        .data(roomServices.getAllRoomsDeleted())
                        .build()
        );
    }

    @GetMapping("/filtered")
    public ResponseEntity<?> getFilteredRoomsPagination(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int limit,
            @RequestParam(value = "roomType", required = false) List<RoomType> roomTypes,
            @RequestParam(value = "status", required = false) List<Boolean> statuses
    ) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get filtered rooms pagination successfully")
                        .data(roomServices.getPaginationFilteredRooms(
                                search,
                                page,
                                limit,
                                roomTypes,
                                statuses
                        ))
                        .build()
        );
    }

    @GetMapping("/{roomId}")
    public ResponseEntity<?> getRoomById(@PathVariable int roomId) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get room by id successfully")
                        .data(roomServices.getRoomById(roomId))
                        .build()
        );
    }

    @PutMapping("/{roomId}")
    public ResponseEntity<?> updateRoom(
            @PathVariable int roomId,
            @RequestBody @Valid CreateRoomRequest request) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Update room successfully")
                        .data(roomServices.updateRoom(roomId, request))
                        .build()
        );
    }

    @DeleteMapping("/{roomId}")
    public ResponseEntity<?> deleteRoom(@PathVariable int roomId) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Delete room successfully")
                        .data(roomServices.deleteRoom(roomId))
                        .build()
        );
    }

    @PutMapping("/{roomId}/restore")
    public ResponseEntity<?> restoreRoom(@PathVariable int roomId) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Restore room successfully")
                        .data(roomServices.restoreRoom(roomId))
                        .build()
        );
    }

    @GetMapping("/room-types")
    public ResponseEntity<?> getRoomTypes() {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get room types successfully")
                        .data(roomServices.getRoomTypes())
                        .build()
        );
    }
}