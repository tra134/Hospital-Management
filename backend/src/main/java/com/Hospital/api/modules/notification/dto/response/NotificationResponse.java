package com.Hospital.api.modules.notification.dto.response;

import com.Hospital.api.modules.notification.constant.NotificationState;
import com.Hospital.api.modules.notification.entity.Notification;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID notificationId,
        String title,
        String content,
        String data,
        NotificationState state,
        Instant createdAt
) {
    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getNotificationId(),
                notification.getTitle(),
                notification.getContent(),
                notification.getData(),
                notification.getState(),
                notification.getCreatedAt()
        );
    }
}