package com.Hospital.api.modules.notification.service;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.notification.dto.response.StaffNotificationResponse;
import com.Hospital.api.modules.notification.event.StaffNotificationEvent;

import java.util.UUID;

public interface IStaffNotificationServices {

    /** Pages are 1-based. */
    PaginationResponse<StaffNotificationResponse> getNotifications(String authorization, boolean unreadOnly,
                                                                   int page, int limit);

    long countUnread(String authorization);

    void markAsRead(String authorization, UUID staffNotificationId);

    int markAllAsRead(String authorization);

    /** Stores one notification per recipient and pushes it to their devices. Returns how many were stored. */
    int deliver(StaffNotificationEvent event);
}
