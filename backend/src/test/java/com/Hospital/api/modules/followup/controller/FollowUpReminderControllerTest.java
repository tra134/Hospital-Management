package com.Hospital.api.modules.followup.controller;

import com.Hospital.api.common.exception.GlobalExceptionHandler;
import com.Hospital.api.modules.followup.constant.FollowUpSource;
import com.Hospital.api.modules.followup.constant.FollowUpState;
import com.Hospital.api.modules.followup.dto.response.FollowUpReminderResponse;
import com.Hospital.api.modules.followup.service.IFollowUpReminderServices;
import com.Hospital.api.modules.followup.service.impl.FollowUpReminderScheduler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class FollowUpReminderControllerTest {

    @Mock
    private IFollowUpReminderServices services;

    @Test
    @DisplayName("GET /api/patients/follow-ups lists the patient's reminders")
    void list() throws Exception {
        FollowUpReminderController controller = new FollowUpReminderController(services);
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        when(services.getMyReminders("Bearer t")).thenReturn(List.of(new FollowUpReminderResponse(
                UUID.randomUUID(), UUID.randomUUID(), "Nguyễn Văn A", LocalDate.of(2026, 12, 30), "Tim mạch",
                "BS Tâm", FollowUpSource.MEDICAL_EXAMINATION, FollowUpState.PENDING)));

        mockMvc.perform(get("/api/patients/follow-ups").header("Authorization", "Bearer t"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].followUpDate").value("2026-12-30"))
                .andExpect(jsonPath("$.data[0].departmentName").value("Tim mạch"));
        assertThat(FollowUpReminderController.class.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasRole('ROLE_USER')");
    }

    @Test
    @DisplayName("The scheduler runs daily at 08:00 hospital time, only when scheduling is on, and sends the due reminders")
    void scheduler() throws Exception {
        FollowUpReminderScheduler scheduler = new FollowUpReminderScheduler(services);

        scheduler.sendFollowUpReminders();

        verify(services).sendDueReminders();
        Scheduled scheduled = FollowUpReminderScheduler.class.getMethod("sendFollowUpReminders")
                .getAnnotation(Scheduled.class);
        assertThat(scheduled.cron()).isEqualTo("0 0 8 * * *");
        assertThat(scheduled.zone()).isEqualTo("Asia/Ho_Chi_Minh");
        assertThat(FollowUpReminderScheduler.class.getAnnotation(ConditionalOnProperty.class).name())
                .containsExactly("app.scheduling.enabled");
    }
}
