package com.Hospital.api.services;

import com.Hospital.api.constant.NotificationState;
import com.Hospital.api.dto.response.NotificationResponse;
import com.Hospital.api.dto.response.PaginationResponse;

import java.util.UUID;

public interface INotificationServices {

    void updateNotificationState(String authorization,
                                 UUID notificationId,
                                 NotificationState state);

    PaginationResponse<NotificationResponse> getNotifications(String authorization,
                                                              int page,
                                                              int limit);
}