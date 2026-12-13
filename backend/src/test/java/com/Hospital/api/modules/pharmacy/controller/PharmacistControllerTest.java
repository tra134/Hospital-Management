package com.Hospital.api.modules.pharmacy.controller;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.GlobalExceptionHandler;
import com.Hospital.api.modules.pharmacy.dto.response.PharmacistPrescriptionResponse;
import com.Hospital.api.modules.pharmacy.service.IMedicineServices;
import com.Hospital.api.modules.pharmacy.service.IPharmacistServices;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PharmacistControllerTest {

    private MockMvc mockMvc;

    @Mock
    private IPharmacistServices pharmacistServices;
    @Mock
    private IMedicineServices medicineServices;

    @InjectMocks
    private PharmacistController controller;

    private final UUID prescriptionId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private PharmacistPrescriptionResponse response(boolean dispensed) {
        return new PharmacistPrescriptionResponse(prescriptionId, "ABC123", "Patient", null, "Doctor",
                "Cardiology", null, null, 4000, dispensed, dispensed ? "Pharmacist A" : null, List.of());
    }

    @Test
    @DisplayName("GET /api/pharmacist/prescriptions passes page and limit and wraps the page")
    void getPendingPrescriptions() throws Exception {
        when(pharmacistServices.getPendingPrescriptions(2, 5)).thenReturn(
                PaginationResponse.<PharmacistPrescriptionResponse>builder()
                        .totalPages(1).totalItems(1).page(2).limit(5).items(List.of(response(false))).build());

        mockMvc.perform(get("/api/pharmacist/prescriptions").param("page", "2").param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.items[0].prescriptionCode", is("ABC123")))
                .andExpect(jsonPath("$.data.items[0].dispensed", is(false)));
    }

    @Test
    @DisplayName("PUT /api/pharmacist/prescriptions/{id}/dispense forwards the token")
    void dispensePrescription() throws Exception {
        when(pharmacistServices.dispensePrescription("Bearer t", prescriptionId)).thenReturn(response(true));

        mockMvc.perform(put("/api/pharmacist/prescriptions/{id}/dispense", prescriptionId)
                        .header("Authorization", "Bearer t"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", is("Dispense prescription successfully")))
                .andExpect(jsonPath("$.data.pharmacistName", is("Pharmacist A")));

        verify(pharmacistServices).dispensePrescription("Bearer t", prescriptionId);
    }

    @Test
    @DisplayName("PUT /api/pharmacist/prescriptions/{id}/dispense returns 400 when already dispensed")
    void dispensePrescription_badRequest() throws Exception {
        when(pharmacistServices.dispensePrescription("Bearer t", prescriptionId))
                .thenThrow(new BadRequestException("Prescription has been dispensed"));

        mockMvc.perform(put("/api/pharmacist/prescriptions/{id}/dispense", prescriptionId)
                        .header("Authorization", "Bearer t"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @Test
    @DisplayName("GET /api/pharmacist/medicines searches medicines")
    void getMedicines() throws Exception {
        when(medicineServices.getMedicines("para", 10)).thenReturn(List.of());

        mockMvc.perform(get("/api/pharmacist/medicines").param("q", "para"))
                .andExpect(status().isOk());

        verify(medicineServices).getMedicines("para", 10);
    }
}
