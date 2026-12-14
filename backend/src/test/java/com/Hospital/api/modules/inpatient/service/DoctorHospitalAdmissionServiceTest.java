package com.Hospital.api.modules.inpatient.service;

import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.repository.HospitalAdmissionRepository;
import com.Hospital.api.modules.inpatient.service.impl.HospitalAdmissionServicesImpl;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DoctorHospitalAdmissionServiceTest {

    @Mock
    private IDoctorServices doctorServices;
    @Mock
    private HospitalAdmissionRepository hospitalAdmissionRepository;
    @InjectMocks
    private HospitalAdmissionServicesImpl service;

    private Doctor doctor;
    private HospitalAdmission admission;

    @BeforeEach
    void setUp() {
        Department department = new Department();
        department.setDepartmentId(1);
        department.setDepartmentName("Nội");
        doctor = new Doctor();
        doctor.setStaffId(UUID.randomUUID());
        doctor.setDepartment(department);
        PatientProfile profile = new PatientProfile();
        profile.setFullName("Nguyễn Văn A");
        admission = new HospitalAdmission();
        admission.setHospitalAdmissionId(UUID.randomUUID());
        admission.setHospitalAdmissionCode("HA1");
        admission.setDepartment(department);
        admission.setPatientProfile(profile);
        admission.setState(HospitalAdmissionState.BEING_TREATED);
        when(doctorServices.getDoctorByToken("t")).thenReturn(doctor);
    }

    @Test
    @DisplayName("A doctor sees only the admissions they treat, with 1-based paging")
    void doctor_ownAdmissions() {
        when(hospitalAdmissionRepository.findByDoctorAndStateAndDeletedIsFalseOrderByAdmissionDateDesc(
                doctor, HospitalAdmissionState.BEING_TREATED, PageRequest.of(1, 5)))
                .thenReturn(new PageImpl<>(List.of(admission), PageRequest.of(1, 5), 6));

        var result = service.getDoctorHospitalAdmissions("t", HospitalAdmissionState.BEING_TREATED, 2, 5);

        assertThat(result.page()).isEqualTo(2);
        assertThat(result.totalItems()).isEqualTo(6);
        assertThat(result.items()).hasSize(1);
        assertThat(result.items().get(0).patientName()).isEqualTo("Nguyễn Văn A");
        assertThat(result.items().get(0).hospitalAdmissionCode()).isEqualTo("HA1");
    }

    @Test
    @DisplayName("A head doctor sees the admissions of the whole department")
    void headDoctor_departmentAdmissions() {
        doctor.setHeadOfDepartment(true);
        when(hospitalAdmissionRepository.findByDepartmentAndStateAndDeletedIsFalseOrderByAdmissionDateDesc(
                doctor.getDepartment(), HospitalAdmissionState.BEING_TREATED, PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of(admission)));

        var result = service.getDoctorHospitalAdmissions("t", HospitalAdmissionState.BEING_TREATED, 1, 10);

        assertThat(result.items()).hasSize(1);
        verify(hospitalAdmissionRepository).findByDepartmentAndStateAndDeletedIsFalseOrderByAdmissionDateDesc(
                doctor.getDepartment(), HospitalAdmissionState.BEING_TREATED, PageRequest.of(0, 10));
    }
}
