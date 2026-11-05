package com.Hospital.api.modules.notification.controller;

import com.Hospital.api.modules.notification.constant.NotificationState;
import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.notification.service.INotificationServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@PreAuthorize("hasRole('USER')")
public class NotificationController {

    private final INotificationServices notificationServices;

    public NotificationController(INotificationServices notificationServices) {
        this.notificationServices = notificationServices;
    }

    @PutMapping("/{notificationId}/read")
    public ResponseEntity<?> markAsRead(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("notificationId") UUID notificationId
    ) {
        notificationServices.updateNotificationState(authorization, notificationId, NotificationState.RECEIVED);
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Notification marked as read")
                        .data(true)
                        .statusCode(200)
                        .build()
        );
    }

    @GetMapping
    public ResponseEntity<?> getNotifications(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(name = "page", required = false, defaultValue = "1") int page,
            @RequestParam(name = "limit", required = false, defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Get all notifications successfully")
                        .data(notificationServices.getNotifications(authorization, page, limit))
                        .build()
        );
    }

    @DeleteMapping("/{notificationId}")
    public ResponseEntity<?> deleteNotification(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("notificationId") UUID notificationId
    ) {
        notificationServices.updateNotificationState(authorization, notificationId, NotificationState.DELETED);
        return ResponseEntity.ok(
                GeneralResponse.builder()
                        .success(true)
                        .message("Delete notification successfully")
                        .data(true)
                        .statusCode(200)
                        .build()
        );
    }
}