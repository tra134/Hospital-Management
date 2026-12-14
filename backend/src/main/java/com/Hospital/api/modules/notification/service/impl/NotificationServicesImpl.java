package com.Hospital.api.modules.notification.service.impl;

import com.Hospital.api.modules.notification.constant.NotificationState;
import com.Hospital.api.modules.notification.dto.response.NotificationResponse;
import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.notification.entity.Notification;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.notification.repository.NotificationRepository;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.notification.service.INotificationServices;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class NotificationServicesImpl implements INotificationServices {

    private final IAccountServices accountServices;
    private final NotificationRepository notificationRepository;

    public NotificationServicesImpl(IAccountServices accountServices,
                                    NotificationRepository notificationRepository) {
        this.accountServices = accountServices;
        this.notificationRepository = notificationRepository;
    }

    @Override
    public void updateNotificationState(String authorization,
                                        UUID notificationId,
                                        NotificationState state) {
        Account account = accountServices.findAccountByToken(authorization);
        Notification notification = notificationRepository
                .findByNotificationIdAndAccount(notificationId, account)
                .orElseThrow(() -> new NotFoundException("Notification not found", 10009));

        notification.setState(state);

        if (state == NotificationState.DELETED) {
            notification.setDeleted(true);
        }
        notificationRepository.save(notification);
    }

    @Override
    public PaginationResponse<NotificationResponse> getNotifications(String authorization,
                                                                     int page,
                                                                     int limit) {
        Account account = accountServices.findAccountByToken(authorization);
        // page is 1-based for this endpoint (controller default is 1); Spring pages are 0-based
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), Math.max(limit, 1));
        Page<Notification> notifications = notificationRepository
                .findByAccountAndDeletedIsFalseOrderByCreatedAtDesc(account, pageable);

        return PaginationResponse.<NotificationResponse>builder()
                .limit(limit)
                .page(page)
                .totalPages(notifications.getTotalPages())
                .totalItems((int) notifications.getTotalElements())
                .items(notifications.stream().map(NotificationResponse::from).toList())
                .build();
    }
}