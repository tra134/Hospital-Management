package com.Hospital.api.modules.schedule.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.schedule.service.IScheduleDoctorServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Date;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/doctor-schedules")
@PreAuthorize("hasRole('ADMIN')")
public class DoctorScheduleAdminController {

    private final IScheduleDoctorServices scheduleDoctorServices;

    public DoctorScheduleAdminController(IScheduleDoctorServices scheduleDoctorServices) {
        this.scheduleDoctorServices = scheduleDoctorServices;
    }

    @GetMapping("/room")
    public ResponseEntity<?> getDoctorScheduleByRoomAndDate(@RequestParam int roomId,
                                                            @RequestParam LocalDate date) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get schedule successfully")
                        .data(scheduleDoctorServices.getDoctorSchedulesByRoomAndDateAdmin(roomId, date))
                        .build()
        );
    }

    @GetMapping("/doctor")
    public ResponseEntity<?> getDoctorScheduleByDoctorAndDate(@RequestParam UUID staffId,
                                                              @RequestParam LocalDate date) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get schedule successfully")
                        .data(scheduleDoctorServices.getDoctorSchedulesByDoctorAndDateAdmin(staffId, date))
                        .build()
        );
    }

    @GetMapping("/{staffId}/date-has-schedule")
    public ResponseEntity<?> getDateHasDoctorSchedule(@PathVariable UUID staffId) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get schedule successfully")
                        .data(scheduleDoctorServices.getDateHasDoctorSchedule(staffId))
                        .build()
        );
    }

    @GetMapping("/room/{roomId}/date-has-schedule")
    public ResponseEntity<?> getDateHasDoctorScheduleRoom(@PathVariable int roomId) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get schedule successfully")
                        .data(scheduleDoctorServices.getDateHasDoctorScheduleRoom(roomId))
                        .build()
        );
    }
}