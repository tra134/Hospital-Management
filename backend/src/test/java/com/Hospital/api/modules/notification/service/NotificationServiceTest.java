package com.Hospital.api.modules.notification.service;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.notification.constant.NotificationState;
import com.Hospital.api.modules.notification.dto.response.NotificationResponse;
import com.Hospital.api.modules.notification.entity.Notification;
import com.Hospital.api.modules.notification.repository.NotificationRepository;
import com.Hospital.api.modules.notification.service.impl.NotificationServicesImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    private static final String AUTH = "Bearer token";

    @Mock
    private IAccountServices accountServices;

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationServicesImpl notificationServices;

    private Account account;
    private Notification notification;
    private UUID notificationId;

    @BeforeEach
    void setUp() {
        account = new Account();
        account.setUserId(UUID.randomUUID());

        notificationId = UUID.randomUUID();
        notification = new Notification();
        notification.setNotificationId(notificationId);
        notification.setTitle("Title");
        notification.setAccount(account);
    }

    private Pageable captureRequestedPage(int page, int limit) {
        when(accountServices.findAccountByToken(AUTH)).thenReturn(account);
        Page<Notification> result = new PageImpl<>(List.of(notification));
        when(notificationRepository.findByAccountAndDeletedIsFalseOrderByCreatedAtDesc(eq(account), any(Pageable.class)))
                .thenReturn(result);

        PaginationResponse<NotificationResponse> response = notificationServices.getNotifications(AUTH, page, limit);

        assertThat(response.items()).hasSize(1);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(notificationRepository)
                .findByAccountAndDeletedIsFalseOrderByCreatedAtDesc(eq(account), captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("Page 1 (the controller default) should request the first zero-based page")
    void getNotifications_firstPage_requestsPageZero() {
        Pageable requested = captureRequestedPage(1, 10);

        assertThat(requested.getPageNumber()).isZero();
        assertThat(requested.getPageSize()).isEqualTo(10);
    }

    @Test
    @DisplayName("Page 3 should request zero-based page 2")
    void getNotifications_thirdPage_requestsPageTwo() {
        Pageable requested = captureRequestedPage(3, 5);

        assertThat(requested.getPageNumber()).isEqualTo(2);
        assertThat(requested.getPageSize()).isEqualTo(5);
    }

    @Test
    @DisplayName("Page 0 and limit 0 should be clamped instead of throwing")
    void getNotifications_invalidPageAndLimit_areClamped() {
        Pageable requested = captureRequestedPage(0, 0);

        assertThat(requested.getPageNumber()).isZero();
        assertThat(requested.getPageSize()).isEqualTo(1);
    }

    @Test
    @DisplayName("Updating an unknown notification should be rejected with code 10009")
    void updateNotificationState_notFound_throwsBadRequest() {
        when(accountServices.findAccountByToken(AUTH)).thenReturn(account);
        when(notificationRepository.findByNotificationIdAndAccount(notificationId, account))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationServices
                .updateNotificationState(AUTH, notificationId, NotificationState.RECEIVED))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Notification not found");
    }

    @Test
    @DisplayName("Deleting a notification should set state DELETED and the deleted flag")
    void updateNotificationState_delete_setsDeletedFlag() {
        when(accountServices.findAccountByToken(AUTH)).thenReturn(account);
        when(notificationRepository.findByNotificationIdAndAccount(notificationId, account))
                .thenReturn(Optional.of(notification));

        notificationServices.updateNotificationState(AUTH, notificationId, NotificationState.DELETED);

        assertThat(notification.getState()).isEqualTo(NotificationState.DELETED);
        assertThat(notification.isDeleted()).isTrue();
        verify(notificationRepository).save(notification);
    }

    @Test
    @DisplayName("Marking as read should not set the deleted flag")
    void updateNotificationState_read_keepsNotDeleted() {
        when(accountServices.findAccountByToken(AUTH)).thenReturn(account);
        when(notificationRepository.findByNotificationIdAndAccount(notificationId, account))
                .thenReturn(Optional.of(notification));

        notificationServices.updateNotificationState(AUTH, notificationId, NotificationState.RECEIVED);

        assertThat(notification.getState()).isEqualTo(NotificationState.RECEIVED);
        assertThat(notification.isDeleted()).isFalse();
        verify(notificationRepository).save(notification);
    }
}
