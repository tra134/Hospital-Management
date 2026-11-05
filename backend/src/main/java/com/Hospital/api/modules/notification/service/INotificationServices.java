package com.Hospital.api.modules.notification.service;

import com.Hospital.api.modules.notification.constant.NotificationState;
import com.Hospital.api.modules.notification.dto.response.NotificationResponse;
import com.Hospital.api.common.dto.PaginationResponse;

import java.util.UUID;

public interface INotificationServices {

    void updateNotificationState(String authorization,
                                 UUID notificationId,
                                 NotificationState state);

    PaginationResponse<NotificationResponse> getNotifications(String authorization,
                                                              int page,
                                                              int limit);
}