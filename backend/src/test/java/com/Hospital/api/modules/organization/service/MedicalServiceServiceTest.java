package com.Hospital.api.modules.organization.service;

import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.modules.organization.constant.ServiceType;
import com.Hospital.api.modules.organization.dto.response.MedicalServiceResponse;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.organization.repository.DepartmentRepository;
import com.Hospital.api.modules.organization.repository.MedicalServiceRepository;
import com.Hospital.api.modules.organization.service.impl.MedicalServiceServicesImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MedicalServiceServiceTest {

    @Mock
    private IDepartmentServices departmentServices;

    @Mock
    private MedicalServiceRepository medicalServiceRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @InjectMocks
    private MedicalServiceServicesImpl medicalServiceServices;

    @Test
    @DisplayName("restoreService: deleted service is restored and saved")
    void restoreService_deleted() {
        MedicalService service = new MedicalService();
        service.setServiceId(7);
        service.setDeleted(true);
        service.setDepartment(new Department());

        when(medicalServiceRepository.findById(7)).thenReturn(Optional.of(service));
        when(medicalServiceRepository.save(any(MedicalService.class))).thenAnswer(i -> i.getArgument(0));

        MedicalServiceResponse response = medicalServiceServices.restoreService(7);

        assertThat(response).isNotNull();
        assertThat(service.isDeleted()).isFalse();
        verify(medicalServiceRepository).save(service);
    }

    @Test
    @DisplayName("restoreService: unknown id throws 404")
    void restoreService_notFound() {
        when(medicalServiceRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> medicalServiceServices.restoreService(99))
                .isInstanceOf(StatusCodeException.class);
        verify(medicalServiceRepository, never()).save(any(MedicalService.class));
    }

    @Test
    @DisplayName("getPaginationFilteredServices: the database cuts the page and counts the total")
    void filteredServices_pagedInDatabase() {
        MedicalService service = new MedicalService();
        service.setServiceId(1);
        service.setDepartment(new Department());
        when(departmentRepository.findByDepartmentNameContaining("x")).thenReturn(List.of());
        when(medicalServiceRepository.findByServiceNameAndServiceTypeOrDepartment(
                eq("x"), eq(List.of(ServiceType.MedicalTest)), eq(List.of()), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(service), PageRequest.of(3, 2), 8));

        var result = medicalServiceServices.getPaginationFilteredServices("x", 3, 2, List.of(ServiceType.MedicalTest));

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(medicalServiceRepository).findByServiceNameAndServiceTypeOrDepartment(
                any(), any(), any(), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(3);
        assertThat(captor.getValue().getPageSize()).isEqualTo(2);
        assertThat(result.total()).isEqualTo(8);
        assertThat(result.medicalServices()).hasSize(1);
    }

    @Test
    @DisplayName("doctorGetAllMedicalTests(page, limit): reads a capped page of active tests")
    void medicalTests_pagedAndCapped() {
        when(medicalServiceRepository.findByServiceTypeAndDeletedIsFalse(eq(ServiceType.MedicalTest), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        medicalServiceServices.doctorGetAllMedicalTests(1, 9999);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(medicalServiceRepository).findByServiceTypeAndDeletedIsFalse(eq(ServiceType.MedicalTest), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(1);
        assertThat(captor.getValue().getPageSize()).isEqualTo(200);
    }
}
