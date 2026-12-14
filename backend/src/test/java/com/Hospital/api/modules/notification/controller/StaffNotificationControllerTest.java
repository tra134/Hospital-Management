package com.Hospital.api.modules.notification.controller;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.common.exception.GlobalExceptionHandler;
import com.Hospital.api.modules.notification.dto.response.StaffNotificationResponse;
import com.Hospital.api.modules.notification.service.IStaffNotificationServices;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class StaffNotificationControllerTest {

    @Mock
    private IStaffNotificationServices services;

    @InjectMocks
    private StaffNotificationController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("Every staff role may use it; patients (ROLE_USER) may not")
    void staffOnly() {
        String rule = StaffNotificationController.class.getAnnotation(PreAuthorize.class).value();

        assertThat(rule).contains("'DOCTOR'", "'HEAD_DOCTOR'", "'NURSE'", "'HEAD_NURSE'", "'PHARMACIST'",
                "'CASHIER'", "'LABORATORY_TECHNICIAN'").doesNotContain("USER");
    }

    @Test
    @DisplayName("GET / defaults to page 1, limit 10, all notifications")
    void list_defaults() throws Exception {
        when(services.getNotifications("Bearer t", false, 1, 10)).thenReturn(
                PaginationResponse.<StaffNotificationResponse>builder()
                        .page(1).limit(10).totalItems(0).totalPages(0).items(List.of()).build());

        mockMvc.perform(get("/api/staff-notifications").header("Authorization", "Bearer t"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(1));
    }

    @Test
    @DisplayName("GET /?unreadOnly=true filters to unread")
    void list_unreadOnly() throws Exception {
        when(services.getNotifications("Bearer t", true, 1, 10)).thenReturn(
                PaginationResponse.<StaffNotificationResponse>builder()
                        .page(1).limit(10).totalItems(0).totalPages(0).items(List.of()).build());

        mockMvc.perform(get("/api/staff-notifications").header("Authorization", "Bearer t").param("unreadOnly", "true"))
                .andExpect(status().isOk());
        verify(services).getNotifications("Bearer t", true, 1, 10);
    }

    @Test
    @DisplayName("GET /unread-count returns {unread: n}")
    void unreadCount() throws Exception {
        when(services.countUnread("Bearer t")).thenReturn(7L);

        mockMvc.perform(get("/api/staff-notifications/unread-count").header("Authorization", "Bearer t"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unread").value(7));
    }

    @Test
    @DisplayName("PUT /{id}/read marks one notification and PUT /read-all marks all")
    void markRead() throws Exception {
        UUID id = UUID.randomUUID();
        when(services.markAllAsRead("Bearer t")).thenReturn(3);

        mockMvc.perform(put("/api/staff-notifications/{id}/read", id).header("Authorization", "Bearer t"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(true));
        mockMvc.perform(put("/api/staff-notifications/read-all").header("Authorization", "Bearer t"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updated").value(3));
        verify(services).markAsRead("Bearer t", id);
    }
}
