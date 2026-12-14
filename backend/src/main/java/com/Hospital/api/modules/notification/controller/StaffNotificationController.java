package com.Hospital.api.modules.notification.controller;

import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.notification.service.IStaffNotificationServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/** Messages between hospital departments (lab, pharmacy, cashier, wards). Staff accounts only. */
@RestController
@RequestMapping("/api/staff-notifications")
@PreAuthorize("hasAnyRole('DOCTOR', 'HEAD_DOCTOR', 'NURSE', 'HEAD_NURSE', 'PHARMACIST', 'CASHIER', "
        + "'LABORATORY_TECHNICIAN', 'SUPPORT_AGENT', 'ADMIN')")
public class StaffNotificationController {
    private final IStaffNotificationServices staffNotificationServices;

    public StaffNotificationController(IStaffNotificationServices staffNotificationServices) {
        this.staffNotificationServices = staffNotificationServices;
    }

    @GetMapping
    public ResponseEntity<?> getNotifications(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(name = "unreadOnly", defaultValue = "false") boolean unreadOnly,
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "limit", defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Get staff notifications successfully",
                staffNotificationServices.getNotifications(authorization, unreadOnly, page, limit)));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<?> countUnread(@RequestHeader("Authorization") String authorization) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "Count unread staff notifications successfully",
                Map.of("unread", staffNotificationServices.countUnread(authorization))));
    }

    @PutMapping("/{staffNotificationId}/read")
    public ResponseEntity<?> markAsRead(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("staffNotificationId") UUID staffNotificationId
    ) {
        staffNotificationServices.markAsRead(authorization, staffNotificationId);
        return ResponseEntity.ok(GeneralResponse.ok("Notification marked as read", true));
    }

    @PutMapping("/read-all")
    public ResponseEntity<?> markAllAsRead(@RequestHeader("Authorization") String authorization) {
        return ResponseEntity.ok(GeneralResponse.ok(
                "All notifications marked as read",
                Map.of("updated", staffNotificationServices.markAllAsRead(authorization))));
    }
}
