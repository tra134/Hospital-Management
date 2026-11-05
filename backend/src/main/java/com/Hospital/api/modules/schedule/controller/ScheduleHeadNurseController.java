package com.Hospital.api.modules.schedule.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.dto.request.CreateExamNurseScheduleRequest;
import com.Hospital.api.modules.schedule.dto.request.CreateInpatientNurseScheduleRequest;
import com.Hospital.api.modules.schedule.dto.request.DeleteAllNurseScheduleRequest;
import com.Hospital.api.modules.staff.constant.NurseType;
import com.Hospital.api.modules.staff.service.INurseServices;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

@RestController
@RequestMapping("/api/head-nurse/schedules")
@PreAuthorize("hasRole('ROLE_HEAD_NURSE')")
public class ScheduleHeadNurseController {
    private final INurseServices nurseServices;
    // Serializes schedule changes within this instance. A database constraint would be the
    // real guard against duplicates across instances (see work_on_improvement.md).
    private final ReentrantLock lock = new ReentrantLock();

    public ScheduleHeadNurseController(INurseServices nurseServices) {
        this.nurseServices = nurseServices;
    }

    @GetMapping("/nurses")
    public ResponseEntity<?> getActiveNursesPagination(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "CLINICAL_NURSE") NurseType nurseType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "6") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get active nurses pagination successfully",
                nurseServices.getPaginationActiveNursesDepartment(authorization, search, nurseType, page, limit)));
    }

    @GetMapping("/rooms")
    public ResponseEntity<?> getRoomsDepartment(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(defaultValue = "EXAMINATION_ROOM") RoomType roomType
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get rooms department successfully",
                nurseServices.getRoomsDepartment(authorization, roomType)));
    }

    @GetMapping("/rooms/{roomId}/examination-room-schedules")
    public ResponseEntity<?> getExaminationRoomSchedules(
            @RequestHeader("Authorization") String authorization,
            @PathVariable int roomId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get examination room schedules successfully",
                nurseServices.getExaminationRoomSchedules(authorization, roomId)));
    }

    @PostMapping("/rooms/{roomId}/examination-room-schedules")
    public ResponseEntity<?> createExaminationRoomSchedules(
            @RequestHeader("Authorization") String authorization,
            @PathVariable int roomId,
            @RequestBody @Valid CreateExamNurseScheduleRequest request
    ) {
        return locked("Create examination room schedules successfully",
                () -> nurseServices.createExaminationRoomSchedules(authorization, roomId, request));
    }

    @PostMapping("/rooms/{roomId}/inpatient-room-schedules")
    public ResponseEntity<?> createInpatientRoomSchedules(
            @RequestHeader("Authorization") String authorization,
            @PathVariable int roomId,
            @RequestBody @Valid CreateInpatientNurseScheduleRequest request
    ) {
        return locked("Create inpatient room schedules successfully",
                () -> nurseServices.createInpatientRoomSchedules(authorization, roomId, request));
    }

    @GetMapping("/rooms/{roomId}/inpatient-room-schedules/{nurseId}")
    public ResponseEntity<?> getInpatientRoomSchedules(
            @RequestHeader("Authorization") String authorization,
            @PathVariable UUID nurseId,
            @RequestParam("month") int month,
            @RequestParam("year") int year,
            @PathVariable int roomId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get inpatient room schedules successfully",
                nurseServices.getInpatientRoomSchedules(authorization, nurseId, roomId, month, year)));
    }

    @GetMapping("/rooms/{roomId}/inpatient-room-schedules")
    public ResponseEntity<?> getInpatientRoomSchedulesByWeek(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(value = "week", required = false) Integer week,
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "name", required = false, defaultValue = "") String name,
            @RequestParam(value = "session", required = false) List<ScheduleSession> session,
            @PathVariable int roomId
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get inpatient room schedules successfully",
                nurseServices.getInpatientRoomSchedulesByWeek(authorization, roomId, week, year, name, session)));
    }

    @DeleteMapping("/{scheduleId}")
    public ResponseEntity<?> deleteExaminationRoomSchedule(
            @RequestHeader("Authorization") String authorization,
            @PathVariable UUID scheduleId
    ) {
        return locked("Delete examination room schedule successfully",
                () -> nurseServices.deleteExaminationRoomSchedule(authorization, scheduleId));
    }

    @PostMapping("/delete-all")
    public ResponseEntity<?> deleteAllNurseSchedules(
            @RequestHeader("Authorization") String authorization,
            @RequestBody @Valid DeleteAllNurseScheduleRequest request
    ) {
        return locked("Delete all nurse schedules successfully",
                () -> nurseServices.deleteAllNurseSchedule(authorization, request.scheduleIds()));
    }

    private <T> ResponseEntity<?> locked(String message, Supplier<T> action) {
        lock.lock();
        try {
            return ResponseEntity.ok(GeneralResponse.ok(message, action.get()));
        } finally {
            lock.unlock();
        }
    }
}
