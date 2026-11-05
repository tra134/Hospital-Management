package com.Hospital.api.modules.organization.controller;

import com.Hospital.api.modules.organization.controller.RoomAdminController;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.dto.request.CreateRoomRequest;
import com.Hospital.api.modules.organization.dto.response.FilteredRoomsResponse;
import com.Hospital.api.modules.organization.dto.response.RoomResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.exception.GlobalExceptionHandler;
import com.Hospital.api.modules.organization.service.IRoomServices;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class RoomAdminControllerTest {

    private MockMvc mockMvc;

    @Mock
    private IRoomServices roomServices;

    @InjectMocks
    private RoomAdminController roomAdminController;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private RoomResponse roomResponse;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(roomAdminController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        roomResponse = new RoomResponse(
                101, "Room A", "Examination room",
                RoomType.EXAMINATION_ROOM, "Cardiology", null,
                0, 0, false);
    }

    // ==================== POST /api/admin/rooms ====================

    @Test
    @DisplayName("POST /api/admin/rooms - should return 200 with valid data")
    void createRoom_success() throws Exception {
        CreateRoomRequest request = new CreateRoomRequest(
                "Room A", "Examination room", 1, RoomType.EXAMINATION_ROOM, null, 5);

        when(roomServices.createRoom(any(CreateRoomRequest.class))).thenReturn(roomResponse);

        mockMvc.perform(post("/api/admin/rooms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Create room successfully")))
                .andExpect(jsonPath("$.data.roomId", is(101)))
                .andExpect(jsonPath("$.data.roomName", is("Room A")))
                .andExpect(jsonPath("$.data.roomType", is("EXAMINATION_ROOM")));

        verify(roomServices).createRoom(any(CreateRoomRequest.class));
    }

    @Test
    @DisplayName("POST /api/admin/rooms - missing roomName should return 400")
    void createRoom_missingRoomName_returnsBadRequest() throws Exception {
        String invalidRequest = """
                {
                    "description": "Examination room",
                    "departmentId": 1,
                    "roomType": "EXAMINATION_ROOM",
                    "capacity": 5
                }
                """;

        mockMvc.perform(post("/api/admin/rooms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verify(roomServices, never()).createRoom(any());
    }

    @Test
    @DisplayName("POST /api/admin/rooms - missing roomType should return 400")
    void createRoom_missingRoomType_returnsBadRequest() throws Exception {
        String invalidRequest = """
                {
                    "roomName": "Room A",
                    "description": "Examination room",
                    "departmentId": 1,
                    "capacity": 0
                }
                """;

        mockMvc.perform(post("/api/admin/rooms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verify(roomServices, never()).createRoom(any());
    }

    // ==================== GET /api/admin/rooms ====================

    @Test
    @DisplayName("GET /api/admin/rooms - should return all rooms")
    void getAllRooms_success() throws Exception {
        when(roomServices.getAllRoomsDeleted()).thenReturn(List.of(roomResponse));

        mockMvc.perform(get("/api/admin/rooms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Get all rooms successfully")))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].roomName", is("Room A")));

        verify(roomServices).getAllRoomsDeleted();
    }

    @Test
    @DisplayName("GET /api/admin/rooms - empty list should return empty array")
    void getAllRooms_empty() throws Exception {
        when(roomServices.getAllRoomsDeleted()).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/rooms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    // ==================== GET /api/admin/rooms/filtered ====================

    @Test
    @DisplayName("GET /api/admin/rooms/filtered - should return paginated results")
    void getFilteredRooms_success() throws Exception {
        FilteredRoomsResponse filteredResponse = new FilteredRoomsResponse(
                List.of(roomResponse), 1, 0, 5);

        when(roomServices.getPaginationFilteredRooms(
                anyString(), anyInt(), anyInt(), any(), any()))
                .thenReturn(filteredResponse);

        mockMvc.perform(get("/api/admin/rooms/filtered")
                        .param("search", "Room")
                        .param("page", "0")
                        .param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Get filtered rooms pagination successfully")))
                .andExpect(jsonPath("$.data.total", is(1)))
                .andExpect(jsonPath("$.data.rooms", hasSize(1)));

        verify(roomServices).getPaginationFilteredRooms(
                eq("Room"), eq(0), eq(5), any(), any());
    }

    @Test
    @DisplayName("GET /api/admin/rooms/filtered - with default params should use defaults")
    void getFilteredRooms_defaultParams() throws Exception {
        FilteredRoomsResponse filteredResponse = new FilteredRoomsResponse(
                List.of(), 0, 0, 5);

        when(roomServices.getPaginationFilteredRooms(
                anyString(), anyInt(), anyInt(), any(), any()))
                .thenReturn(filteredResponse);

        mockMvc.perform(get("/api/admin/rooms/filtered"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)));

        verify(roomServices).getPaginationFilteredRooms(
                eq(""), eq(0), eq(5), any(), any());
    }

    // ==================== GET /api/admin/rooms/{roomId} ====================

    @Test
    @DisplayName("GET /api/admin/rooms/{roomId} - should return room")
    void getRoomById_success() throws Exception {
        when(roomServices.getRoomById(101)).thenReturn(roomResponse);

        mockMvc.perform(get("/api/admin/rooms/{roomId}", 101))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Get room by id successfully")))
                .andExpect(jsonPath("$.data.roomId", is(101)))
                .andExpect(jsonPath("$.data.roomName", is("Room A")));

        verify(roomServices).getRoomById(101);
    }

    @Test
    @DisplayName("GET /api/admin/rooms/{roomId} - non-existing should return 404")
    void getRoomById_notFound() throws Exception {
        when(roomServices.getRoomById(999))
                .thenThrow(new NotFoundException("Room not found"));

        mockMvc.perform(get("/api/admin/rooms/{roomId}", 999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Room not found")));

        verify(roomServices).getRoomById(999);
    }

    // ==================== PUT /api/admin/rooms/{roomId} ====================

    @Test
    @DisplayName("PUT /api/admin/rooms/{roomId} - should update room")
    void updateRoom_success() throws Exception {
        RoomResponse updatedResponse = new RoomResponse(
                101, "Updated Room", "Updated desc",
                RoomType.EXAMINATION_ROOM, "Cardiology", null,
                0, 0, false);

        CreateRoomRequest request = new CreateRoomRequest(
                "Updated Room", "Updated desc", 1, RoomType.EXAMINATION_ROOM, null, 5);

        when(roomServices.updateRoom(eq(101), any(CreateRoomRequest.class)))
                .thenReturn(updatedResponse);

        mockMvc.perform(put("/api/admin/rooms/{roomId}", 101)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Update room successfully")))
                .andExpect(jsonPath("$.data.roomName", is("Updated Room")));

        verify(roomServices).updateRoom(eq(101), any(CreateRoomRequest.class));
    }

    @Test
    @DisplayName("PUT /api/admin/rooms/{roomId} - non-existing should return 404")
    void updateRoom_notFound() throws Exception {
        CreateRoomRequest request = new CreateRoomRequest(
                "Room", "desc", 1, RoomType.EXAMINATION_ROOM, null, 5);

        when(roomServices.updateRoom(eq(999), any(CreateRoomRequest.class)))
                .thenThrow(new NotFoundException("Room not found"));

        mockMvc.perform(put("/api/admin/rooms/{roomId}", 999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Room not found")));
    }

    // ==================== DELETE /api/admin/rooms/{roomId} ====================

    @Test
    @DisplayName("DELETE /api/admin/rooms/{roomId} - should delete room")
    void deleteRoom_success() throws Exception {
        when(roomServices.deleteRoom(101)).thenReturn(true);

        mockMvc.perform(delete("/api/admin/rooms/{roomId}", 101))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Delete room successfully")))
                .andExpect(jsonPath("$.data", is(true)));

        verify(roomServices).deleteRoom(101);
    }

    @Test
    @DisplayName("DELETE /api/admin/rooms/{roomId} - non-existing should return 404")
    void deleteRoom_notFound() throws Exception {
        when(roomServices.deleteRoom(999))
                .thenThrow(new NotFoundException("Room not found"));

        mockMvc.perform(delete("/api/admin/rooms/{roomId}", 999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Room not found")));
    }

    // ==================== PUT /api/admin/rooms/{roomId}/restore ====================

    @Test
    @DisplayName("PUT /api/admin/rooms/{roomId}/restore - should restore room")
    void restoreRoom_success() throws Exception {
        RoomResponse restoredResponse = new RoomResponse(
                101, "Room A", "Examination room",
                RoomType.EXAMINATION_ROOM, "Cardiology", null,
                0, 0, false);

        when(roomServices.restoreRoom(101)).thenReturn(restoredResponse);

        mockMvc.perform(put("/api/admin/rooms/{roomId}/restore", 101))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Restore room successfully")))
                .andExpect(jsonPath("$.data.roomId", is(101)));

        verify(roomServices).restoreRoom(101);
    }

    @Test
    @DisplayName("PUT /api/admin/rooms/{roomId}/restore - non-existing should return 404")
    void restoreRoom_notFound() throws Exception {
        when(roomServices.restoreRoom(999))
                .thenThrow(new NotFoundException("Room not found"));

        mockMvc.perform(put("/api/admin/rooms/{roomId}/restore", 999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Room not found")));
    }

    // ==================== GET /api/admin/rooms/room-types ====================

    @Test
    @DisplayName("GET /api/admin/rooms/room-types - should return all room types")
    void getRoomTypes_success() throws Exception {
        when(roomServices.getRoomTypes()).thenReturn(List.of(RoomType.values()));

        mockMvc.perform(get("/api/admin/rooms/room-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Get room types successfully")))
                .andExpect(jsonPath("$.data", hasSize(RoomType.values().length)))
                .andExpect(jsonPath("$.data", containsInAnyOrder(
                        "EXAMINATION_ROOM", "TREATMENT_ROOM_STANDARD", "TREATMENT_ROOM_VIP",
                        "LABORATORY_ROOM_NORMAL", "LABORATORY_ROOM_ADMISSION", "MEETING_ROOM")));

        verify(roomServices).getRoomTypes();
    }
}
