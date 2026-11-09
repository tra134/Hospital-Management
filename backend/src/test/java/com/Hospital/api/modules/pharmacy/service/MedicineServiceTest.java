package com.Hospital.api.modules.pharmacy.service;

import com.Hospital.api.modules.pharmacy.dto.response.FilteredMedicinesResponse;
import com.Hospital.api.modules.pharmacy.entity.Medicine;
import com.Hospital.api.modules.pharmacy.repository.MedicineRepository;
import com.Hospital.api.modules.pharmacy.service.impl.MedicineServicesImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MedicineServiceTest {

    @Mock
    private MedicineRepository medicineRepository;

    @InjectMocks
    private MedicineServicesImpl medicineServices;

    @Test
    @DisplayName("getPaginationFilteredMedicines clamps page and limit and echoes the clamped values")
    void getPaginationFilteredMedicines_clampsPageAndLimit() {
        when(medicineRepository.findByMedicineNameContainingIgnoreCase(eq(""), any(Pageable.class)))
                .thenReturn(new PageImpl<Medicine>(List.of()));

        FilteredMedicinesResponse response = medicineServices.getPaginationFilteredMedicines(null, -3, 0);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(medicineRepository).findByMedicineNameContainingIgnoreCase(eq(""), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(0);
        assertThat(captor.getValue().getPageSize()).isEqualTo(1);
        assertThat(response.page()).isEqualTo(0);
        assertThat(response.limit()).isEqualTo(1);
    }
}
