package com.Hospital.api.modules.schedule.controller;

import com.Hospital.api.modules.schedule.controller.NurseScheduleController;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.constant.ScheduleType;
import com.Hospital.api.modules.schedule.dto.response.NurseDoctorScheduleItemResponse;
import com.Hospital.api.modules.schedule.dto.response.NurseScheduleItemResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.exception.GlobalExceptionHandler;
import com.Hospital.api.modules.staff.service.INurseServices;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class NurseScheduleControllerTest {

    private MockMvc mockMvc;

    @Mock
    private INurseServices nurseServices;

    @InjectMocks
    private NurseScheduleController nurseScheduleController;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(nurseScheduleController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    // ==================== GET /api/nurse/schedules ====================

    @Test
    @DisplayName("GET /api/nurse/schedules - should return nurse schedules")
    void getNurseSchedules_success() throws Exception {
        NurseScheduleItemResponse scheduleResponse = new NurseScheduleItemResponse(
                UUID.randomUUID(), UUID.randomUUID(), "Nurse Jane",
                101, "Room A", LocalDate.now(), 1,
                ScheduleSession.MORNING, ScheduleType.EXAMINATION);

        when(nurseServices.getNurseSchedules(anyString(), any(), any()))
                .thenReturn(List.of(scheduleResponse));

        mockMvc.perform(get("/api/nurse/schedules")
                        .header("Authorization", "Bearer validtoken"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Success")))
                .andExpect(jsonPath("$.statusCode", is(200)))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].nurseName", is("Nurse Jane")))
                .andExpect(jsonPath("$.data[0].roomName", is("Room A")));

        verify(nurseServices).getNurseSchedules("Bearer validtoken", null, null);
    }

    @Test
    @DisplayName("GET /api/nurse/schedules - with month and year params should pass them")
    void getNurseSchedules_withMonthAndYear() throws Exception {
        NurseScheduleItemResponse scheduleResponse = new NurseScheduleItemResponse(
                UUID.randomUUID(), UUID.randomUUID(), "Nurse Jane",
                101, "Room A", LocalDate.now(), 1,
                ScheduleSession.MORNING, ScheduleType.INPATIENT_EXAMINATION);

        when(nurseServices.getNurseSchedules(anyString(), any(), any()))
                .thenReturn(List.of(scheduleResponse));

        mockMvc.perform(get("/api/nurse/schedules")
                        .header("Authorization", "Bearer validtoken")
                        .param("month", "3")
                        .param("year", "2026"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(1)));

        verify(nurseServices).getNurseSchedules("Bearer validtoken", 3, 2026);
    }

    @Test
    @DisplayName("GET /api/nurse/schedules - empty list should return empty array")
    void getNurseSchedules_empty() throws Exception {
        when(nurseServices.getNurseSchedules(anyString(), any(), any()))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/nurse/schedules")
                        .header("Authorization", "Bearer validtoken"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    @DisplayName("GET /api/nurse/schedules - service exception should return error")
    void getNurseSchedules_serviceException() throws Exception {
        when(nurseServices.getNurseSchedules(anyString(), any(), any()))
                .thenThrow(new BadRequestException("Month and year are required"));

        mockMvc.perform(get("/api/nurse/schedules")
                        .header("Authorization", "Bearer validtoken"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Month and year are required")));
    }

    @Test
    @DisplayName("GET /api/nurse/schedules - not found should return 404")
    void getNurseSchedules_notFound() throws Exception {
        when(nurseServices.getNurseSchedules(anyString(), any(), any()))
                .thenThrow(new NotFoundException("Nurse not found"));

        mockMvc.perform(get("/api/nurse/schedules")
                        .header("Authorization", "Bearer validtoken"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Nurse not found")));
    }

    // ==================== GET /api/nurse/schedules/today-examination-schedules ====================

    @Test
    @DisplayName("GET /api/nurse/schedules/today-examination-schedules - should return schedules")
    void getTodayExaminationSchedules_success() throws Exception {
        NurseDoctorScheduleItemResponse scheduleResponse = new NurseDoctorScheduleItemResponse(
                UUID.randomUUID(), LocalDate.now(), ScheduleSession.MORNING,
                "Room A", "Cardiology",
                UUID.randomUUID(), "Dr. Smith",
                com.Hospital.api.modules.staff.constant.Degree.BS);

        when(nurseServices.getTodayExaminationSchedules(anyString()))
                .thenReturn(List.of(scheduleResponse));

        mockMvc.perform(get("/api/nurse/schedules/today-examination-schedules")
                        .header("Authorization", "Bearer validtoken"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Success")))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].doctorName", is("Dr. Smith")))
                .andExpect(jsonPath("$.data[0].roomName", is("Room A")))
                .andExpect(jsonPath("$.data[0].departmentName", is("Cardiology")));

        verify(nurseServices).getTodayExaminationSchedules("Bearer validtoken");
    }

    @Test
    @DisplayName("GET /api/nurse/schedules/today-examination-schedules - empty list")
    void getTodayExaminationSchedules_empty() throws Exception {
        when(nurseServices.getTodayExaminationSchedules(anyString()))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/nurse/schedules/today-examination-schedules")
                        .header("Authorization", "Bearer validtoken"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    @DisplayName("GET /api/nurse/schedules/today-examination-schedules - nurse not found")
    void getTodayExaminationSchedules_nurseNotFound() throws Exception {
        when(nurseServices.getTodayExaminationSchedules(anyString()))
                .thenThrow(new NotFoundException("Nurse not found"));

        mockMvc.perform(get("/api/nurse/schedules/today-examination-schedules")
                        .header("Authorization", "Bearer validtoken"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Nurse not found")));
    }

    @Test
    @DisplayName("GET /api/nurse/schedules/today-examination-schedules - multiple schedules")
    void getTodayExaminationSchedules_multiple() throws Exception {
        NurseDoctorScheduleItemResponse schedule1 = new NurseDoctorScheduleItemResponse(
                UUID.randomUUID(), LocalDate.now(), ScheduleSession.MORNING,
                "Room A", "Cardiology",
                UUID.randomUUID(), "Dr. Smith",
                com.Hospital.api.modules.staff.constant.Degree.BS);

        NurseDoctorScheduleItemResponse schedule2 = new NurseDoctorScheduleItemResponse(
                UUID.randomUUID(), LocalDate.now(), ScheduleSession.AFTERNOON,
                "Room B", "Cardiology",
                UUID.randomUUID(), "Dr. Jones",
                com.Hospital.api.modules.staff.constant.Degree.ThS);

        when(nurseServices.getTodayExaminationSchedules(anyString()))
                .thenReturn(List.of(schedule1, schedule2));

        mockMvc.perform(get("/api/nurse/schedules/today-examination-schedules")
                        .header("Authorization", "Bearer validtoken"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].doctorName", is("Dr. Smith")))
                .andExpect(jsonPath("$.data[1].doctorName", is("Dr. Jones")))
                .andExpect(jsonPath("$.data[0].scheduleSession", is("MORNING")))
                .andExpect(jsonPath("$.data[1].scheduleSession", is("AFTERNOON")));
    }
}
