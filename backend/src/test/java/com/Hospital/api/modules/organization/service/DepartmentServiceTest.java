package com.Hospital.api.modules.organization.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.organization.dto.request.UpdateDepartmentRequest;
import com.Hospital.api.modules.organization.dto.response.FilteredDepartmentsResponse;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.repository.DepartmentRepository;
import com.Hospital.api.modules.organization.repository.MedicalServiceRepository;
import com.Hospital.api.modules.organization.repository.RoomRepository;
import com.Hospital.api.modules.organization.service.impl.DepartmentServicesImpl;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.staff.repository.DoctorRepository;
import com.Hospital.api.modules.staff.repository.NurseRepository;
import org.junit.jupiter.api.BeforeEach;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private NurseRepository nurseRepository;

    @Mock
    private MedicalServiceRepository medicalServiceRepository;

    @Mock
    private RoomRepository roomRepository;

    @InjectMocks
    private DepartmentServicesImpl departmentServices;

    private Department department;

    @BeforeEach
    void setUp() {
        department = new Department();
        department.setDepartmentId(1);
        department.setDepartmentName("Cardiology");
    }

    @Test
    @DisplayName("updateDepartment: unknown new head doctor throws and current head is not saved")
    void updateDepartment_unknownNewDoctor() {
        UUID newId = UUID.randomUUID();
        Doctor currentHead = new Doctor();
        currentHead.setStaffId(UUID.randomUUID());
        currentHead.setHeadOfDepartment(true);

        when(departmentRepository.findById(1)).thenReturn(Optional.of(department));
        when(doctorRepository.findById(newId)).thenReturn(Optional.empty());
        lenient().when(doctorRepository.findByDepartmentAndHeadOfDepartmentIsTrue(department))
                .thenReturn(Optional.of(currentHead));

        UpdateDepartmentRequest request = new UpdateDepartmentRequest(null, null, newId, null);

        assertThatThrownBy(() -> departmentServices.updateDepartment(1, request))
                .isInstanceOf(NotFoundException.class);
        verify(doctorRepository, never()).save(any(Doctor.class));
        assertThat(currentHead.isHeadOfDepartment()).isTrue();
    }

    @Test
    @DisplayName("updateDepartment: unknown new head nurse throws and current head is not saved")
    void updateDepartment_unknownNewNurse() {
        UUID newId = UUID.randomUUID();
        Nurse currentHead = new Nurse();
        currentHead.setStaffId(UUID.randomUUID());
        currentHead.setHeadOfDepartment(true);

        when(departmentRepository.findById(1)).thenReturn(Optional.of(department));
        when(nurseRepository.findById(newId)).thenReturn(Optional.empty());
        lenient().when(nurseRepository.findByDepartmentAndHeadOfDepartmentIsTrue(department))
                .thenReturn(Optional.of(currentHead));

        UpdateDepartmentRequest request = new UpdateDepartmentRequest(null, null, null, newId);

        assertThatThrownBy(() -> departmentServices.updateDepartment(1, request))
                .isInstanceOf(NotFoundException.class);
        verify(nurseRepository, never()).save(any(Nurse.class));
        assertThat(currentHead.isHeadOfDepartment()).isTrue();
    }

    @Test
    @DisplayName("addDoctorDepartment: doctor already in a department throws BadRequestException")
    void addDoctor_alreadyInDepartment() {
        UUID id = UUID.randomUUID();
        Doctor doctor = new Doctor();
        doctor.setStaffId(id);
        doctor.setDepartment(new Department());

        when(departmentRepository.findById(1)).thenReturn(Optional.of(department));
        when(doctorRepository.findById(id)).thenReturn(Optional.of(doctor));

        assertThatThrownBy(() -> departmentServices.addDoctorDepartment(1, id))
                .isInstanceOf(BadRequestException.class);
        verify(doctorRepository, never()).save(any(Doctor.class));
    }

    @Test
    @DisplayName("addNurseDepartment: nurse already in a department throws BadRequestException")
    void addNurse_alreadyInDepartment() {
        UUID id = UUID.randomUUID();
        Nurse nurse = new Nurse();
        nurse.setStaffId(id);
        nurse.setDepartment(new Department());

        when(departmentRepository.findById(1)).thenReturn(Optional.of(department));
        when(nurseRepository.findById(id)).thenReturn(Optional.of(nurse));

        assertThatThrownBy(() -> departmentServices.addNurseDepartment(1, id))
                .isInstanceOf(BadRequestException.class);
        verify(nurseRepository, never()).save(any(Nurse.class));
    }

    @Test
    @DisplayName("addDoctorDepartment: deleted doctor throws NotFoundException")
    void addDoctor_deleted() {
        UUID id = UUID.randomUUID();
        Doctor doctor = new Doctor();
        doctor.setStaffId(id);
        doctor.setDeleted(true);

        when(departmentRepository.findById(1)).thenReturn(Optional.of(department));
        when(doctorRepository.findById(id)).thenReturn(Optional.of(doctor));

        assertThatThrownBy(() -> departmentServices.addDoctorDepartment(1, id))
                .isInstanceOf(NotFoundException.class);
        verify(doctorRepository, never()).save(any(Doctor.class));
    }

    @Test
    @DisplayName("addNurseDepartment: deleted nurse throws NotFoundException")
    void addNurse_deleted() {
        UUID id = UUID.randomUUID();
        Nurse nurse = new Nurse();
        nurse.setStaffId(id);
        nurse.setDeleted(true);

        when(departmentRepository.findById(1)).thenReturn(Optional.of(department));
        when(nurseRepository.findById(id)).thenReturn(Optional.of(nurse));

        assertThatThrownBy(() -> departmentServices.addNurseDepartment(1, id))
                .isInstanceOf(NotFoundException.class);
        verify(nurseRepository, never()).save(any(Nurse.class));
    }

    @Test
    @DisplayName("getPaginationFilteredDepartments: page past the end returns empty list with correct total")
    void pagination_pastEnd() {
        when(departmentRepository.findByDepartmentNameContaining(eq(""), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(5, 10), 1));

        FilteredDepartmentsResponse response = departmentServices.getPaginationFilteredDepartments("", 5, 10);

        assertThat(response.departments()).isEmpty();
        assertThat(response.total()).isEqualTo(1);
        assertThat(response.page()).isEqualTo(5);
    }

    @Test
    @DisplayName("getPaginationFilteredDepartments: the page is cut by the database and sorted by name")
    void pagination_usesPageable() {
        when(departmentRepository.findByDepartmentNameContaining(eq("Tim"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(department), PageRequest.of(1, 1), 3));

        FilteredDepartmentsResponse response = departmentServices.getPaginationFilteredDepartments("Tim", 1, 1);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(departmentRepository).findByDepartmentNameContaining(eq("Tim"), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(1);
        assertThat(captor.getValue().getPageSize()).isEqualTo(1);
        assertThat(captor.getValue().getSort().getOrderFor("departmentName")).isNotNull();
        assertThat(response.departments()).hasSize(1);
        assertThat(response.total()).isEqualTo(3);
        verify(departmentRepository, never()).findByDepartmentNameContaining("Tim");
    }
}
