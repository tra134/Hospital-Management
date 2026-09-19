package com.Hospital.api.dto.response;

import com.Hospital.api.constant.NotificationState;
import com.Hospital.api.entity.Notification;

import java.util.Date;
import java.util.UUID;

public record NotificationResponse(
        UUID notificationId,
        String title,
        String content,
        String data,
        NotificationState state,
        Date createdAt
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