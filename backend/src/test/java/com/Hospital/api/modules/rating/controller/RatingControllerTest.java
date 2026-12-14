package com.Hospital.api.modules.rating.controller;

import com.Hospital.api.modules.rating.dto.request.AddRatingRequest;
import com.Hospital.api.modules.rating.dto.response.RatingResponse;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.exception.GlobalExceptionHandler;
import com.Hospital.api.modules.rating.service.IRatingServices;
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

import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class RatingControllerTest {

    private MockMvc mockMvc;

    @Mock
    private IRatingServices ratingServices;

    @InjectMocks
    private RatingController ratingController;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private UUID bookingId;
    private RatingResponse ratingResponse;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(ratingController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        bookingId = UUID.randomUUID();
        ratingResponse = new RatingResponse(true, 5.0, "Great doctor", "Great doctor", Instant.now());
    }

    @Test
    @DisplayName("POST /api/rating - should return 200 with valid data")
    void addRating_success() throws Exception {
        AddRatingRequest request = new AddRatingRequest(5, "Great doctor", "BN12345678", bookingId);

        when(ratingServices.addRating(eq("Bearer t"), any(AddRatingRequest.class))).thenReturn(ratingResponse);

        mockMvc.perform(post("/api/rating")
                        .header("Authorization", "Bearer t")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Rated successfully")))
                .andExpect(jsonPath("$.data.rated", is(true)))
                .andExpect(jsonPath("$.data.rating", is(5.0)))
                .andExpect(jsonPath("$.data.review", is("Great doctor")));

        verify(ratingServices).addRating(eq("Bearer t"), any(AddRatingRequest.class));
    }

    @Test
    @DisplayName("POST /api/rating - null rating value should return 400")
    void addRating_invalidRatingValue_returnsBadRequest() throws Exception {
        String invalidRequest = """
                {
                    "rating": null,
                    "review": "Good",
                    "patientCode": "BN12345678",
                    "bookingId": "%s"
                }
                """.formatted(bookingId);

        mockMvc.perform(post("/api/rating")
                        .header("Authorization", "Bearer t")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verify(ratingServices, never()).addRating(any(), any());
    }

    @Test
    @DisplayName("POST /api/rating - missing patientCode should return 400")
    void addRating_missingPatientCode_returnsBadRequest() throws Exception {
        String invalidRequest = """
                {
                    "rating": 5,
                    "review": "Good",
                    "bookingId": "%s"
                }
                """.formatted(bookingId);

        mockMvc.perform(post("/api/rating")
                        .header("Authorization", "Bearer t")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verify(ratingServices, never()).addRating(any(), any());
    }

    @Test
    @DisplayName("POST /api/rating - missing bookingId should return 400")
    void addRating_missingBookingId_returnsBadRequest() throws Exception {
        String invalidRequest = """
                {
                    "rating": 5,
                    "review": "Good",
                    "patientCode": "BN12345678"
                }
                """;

        mockMvc.perform(post("/api/rating")
                        .header("Authorization", "Bearer t")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest());

        verify(ratingServices, never()).addRating(any(), any());
    }

    @Test
    @DisplayName("GET /api/rating/{bookingId} - should return rating data")
    void getRatingByBookingId_success() throws Exception {
        when(ratingServices.getRatingByBookingId(bookingId)).thenReturn(ratingResponse);

        mockMvc.perform(get("/api/rating/{bookingId}", bookingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.message", is("Get rating successfully")))
                .andExpect(jsonPath("$.data.rated", is(true)))
                .andExpect(jsonPath("$.data.rating", is(5.0)))
                .andExpect(jsonPath("$.data.review", is("Great doctor")));

        verify(ratingServices).getRatingByBookingId(bookingId);
    }

    @Test
    @DisplayName("GET /api/rating/{bookingId} - should return 404 when not found")
    void getRatingByBookingId_notFound() throws Exception {
        when(ratingServices.getRatingByBookingId(bookingId))
                .thenThrow(new NotFoundException("Phiếu đặt khám không tồn tại"));

        mockMvc.perform(get("/api/rating/{bookingId}", bookingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("Phiếu đặt khám không tồn tại")));

        verify(ratingServices).getRatingByBookingId(bookingId);
    }
}
