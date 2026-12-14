package com.Hospital.api.modules.notification.dto.response;

import com.Hospital.api.modules.notification.constant.StaffNotificationType;
import com.Hospital.api.modules.notification.entity.StaffNotification;

import java.time.Instant;
import java.util.UUID;

public record StaffNotificationResponse(
        UUID staffNotificationId,
        StaffNotificationType type,
        String title,
        String content,
        String referenceType,
        String referenceId,
        boolean read,
        Instant readAt,
        Instant createdAt
) {
    public static StaffNotificationResponse from(StaffNotification notification) {
        return new StaffNotificationResponse(
                notification.getStaffNotificationId(),
                notification.getType(),
                notification.getTitle(),
                notification.getContent(),
                notification.getReferenceType(),
                notification.getReferenceId(),
                notification.isRead(),
                notification.getReadAt(),
                notification.getCreatedAt()
        );
    }
}
