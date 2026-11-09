package com.Hospital.api.modules.staff.service;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.rating.entity.Rating;
import com.Hospital.api.modules.account.repository.AccountRepository;
import com.Hospital.api.modules.staff.repository.DoctorRepository;
import com.Hospital.api.modules.schedule.repository.DoctorScheduleRepository;
import com.Hospital.api.modules.examination.repository.MedicalExaminationRepository;
import com.Hospital.api.modules.rating.repository.RatingRepository;
import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.modules.statistics.dto.response.PatientStatisticsResponse;
import com.Hospital.api.modules.statistics.dto.response.RatingStatisticsResponse;
import com.Hospital.api.modules.staff.dto.response.HeadDoctorResponse;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.security.JwtTokenProvider;
import com.Hospital.api.modules.organization.service.IDepartmentServices;
import com.Hospital.api.modules.staff.service.impl.DoctorServicesImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DoctorServiceTest {

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private DoctorScheduleRepository doctorScheduleRepository;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private RatingRepository ratingRepository;

    @Mock
    private IDepartmentServices departmentServices;

    @Mock
    private MedicalExaminationRepository medicalExaminationRepository;

    @InjectMocks
    private DoctorServicesImpl doctorServices;

    private Doctor doctor;
    private UUID staffId;
    private Department department;

    @BeforeEach
    void setUp() {
        staffId = UUID.randomUUID();

        department = new Department();
        department.setDepartmentId(1);
        department.setDepartmentName("Cardiology");

        doctor = new Doctor();
        doctor.setStaffId(staffId);
        doctor.setFullName("Dr. Smith");
        doctor.setDegree(Degree.BS);
        doctor.setRating(4.5);
        doctor.setHeadOfDepartment(false);
        doctor.setDepartment(department);
        doctor.setDeleted(false);
        doctor.setRatings(new ArrayList<>());
    }

    // ==================== getDoctorById ====================

    @Test
    @DisplayName("Get doctor by existing ID should return doctor")
    void getDoctorById_success() {
        when(doctorRepository.findById(staffId)).thenReturn(Optional.of(doctor));

        Doctor result = doctorServices.getDoctorById(staffId);

        assertThat(result).isNotNull();
        assertThat(result.getStaffId()).isEqualTo(staffId);
        assertThat(result.getFullName()).isEqualTo("Dr. Smith");
        verify(doctorRepository).findById(staffId);
    }

    @Test
    @DisplayName("Get doctor by non-existing ID should throw NotFoundException")
    void getDoctorById_notFound_throwsException() {
        UUID unknownId = UUID.randomUUID();
        when(doctorRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> doctorServices.getDoctorById(unknownId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Doctor not found");
    }

    // ==================== deleteHeadDoctor ====================

    @Test
    @DisplayName("Delete head doctor should remove head status")
    void deleteHeadDoctor_success() {
        doctor.setHeadOfDepartment(true);
        when(doctorRepository.findById(staffId)).thenReturn(Optional.of(doctor));
        when(doctorRepository.save(any(Doctor.class))).thenAnswer(inv -> inv.getArgument(0));

        boolean result = doctorServices.deleteHeadDoctor(staffId);

        assertThat(result).isTrue();
        assertThat(doctor.isHeadOfDepartment()).isFalse();
        verify(doctorRepository).save(doctor);
    }

    @Test
    @DisplayName("Delete head doctor with non-existing ID should throw")
    void deleteHeadDoctor_notFound_throwsException() {
        UUID unknownId = UUID.randomUUID();
        when(doctorRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> doctorServices.deleteHeadDoctor(unknownId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Doctor not found");
    }

    // ==================== getDoctorByToken ====================

    @Test
    @DisplayName("Get doctor by valid token should succeed")
    void getDoctorByToken_success() {
        UUID userId = UUID.randomUUID();
        Account account = new Account();
        account.setUserId(userId);
        account.setStaff(doctor);
        account.setDeleted(false);

        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(userId.toString());
        when(accountRepository.findById(userId)).thenReturn(Optional.of(account));
        when(doctorRepository.findById(staffId)).thenReturn(Optional.of(doctor));

        Doctor result = doctorServices.getDoctorByToken("Bearer validtoken");

        assertThat(result).isNotNull();
        assertThat(result.getFullName()).isEqualTo("Dr. Smith");
        verify(jwtTokenProvider).getUserIdFromJwt("validtoken");
    }

    @Test
    @DisplayName("Get doctor by token with non-existing account should throw")
    void getDoctorByToken_accountNotFound_throwsException() {
        UUID userId = UUID.randomUUID();

        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(userId.toString());
        when(accountRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> doctorServices.getDoctorByToken("Bearer validtoken"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Account not found");
    }

    @Test
    @DisplayName("Get doctor by token with deleted account should throw")
    void getDoctorByToken_deletedAccount_throwsException() {
        UUID userId = UUID.randomUUID();
        Account account = new Account();
        account.setUserId(userId);
        account.setDeleted(true);

        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(userId.toString());
        when(accountRepository.findById(userId)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> doctorServices.getDoctorByToken("Bearer validtoken"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Account not found");
    }

    @Test
    @DisplayName("Get doctor by token with no staff should throw")
    void getDoctorByToken_noStaff_throwsException() {
        UUID userId = UUID.randomUUID();
        Account account = new Account();
        account.setUserId(userId);
        account.setStaff(null);
        account.setDeleted(false);

        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(userId.toString());
        when(accountRepository.findById(userId)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> doctorServices.getDoctorByToken("Bearer validtoken"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Doctor not found");
    }

    @Test
    @DisplayName("Get doctor by token with deleted doctor should throw")
    void getDoctorByToken_deletedDoctor_throwsException() {
        UUID userId = UUID.randomUUID();
        doctor.setDeleted(true);
        Account account = new Account();
        account.setUserId(userId);
        account.setStaff(doctor);
        account.setDeleted(false);

        when(jwtTokenProvider.getUserIdFromJwt("validtoken")).thenReturn(userId.toString());
        when(accountRepository.findById(userId)).thenReturn(Optional.of(account));
        when(doctorRepository.findById(staffId)).thenReturn(Optional.of(doctor));

        assertThatThrownBy(() -> doctorServices.getDoctorByToken("Bearer validtoken"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Doctor not found");
    }

    // ==================== findHeadDoctor ====================

    @Test
    @DisplayName("Find head doctor when exists should return doctor")
    void findHeadDoctor_success() {
        doctor.setHeadOfDepartment(true);
        when(doctorRepository.findByDepartmentAndHeadOfDepartmentIsTrue(department))
                .thenReturn(Optional.of(doctor));

        Doctor result = doctorServices.findHeadDoctor(department);

        assertThat(result).isNotNull();
        assertThat(result.isHeadOfDepartment()).isTrue();
    }

    @Test
    @DisplayName("Find head doctor when none exists should return null")
    void findHeadDoctor_notFound_returnsNull() {
        when(doctorRepository.findByDepartmentAndHeadOfDepartmentIsTrue(department))
                .thenReturn(Optional.empty());

        Doctor result = doctorServices.findHeadDoctor(department);

        assertThat(result).isNull();
    }

    // ==================== getAllHeadDoctors ====================

    @Test
    @DisplayName("Get all head doctors should return list")
    void getAllHeadDoctors_success() {
        Doctor headDoctor = new Doctor();
        headDoctor.setStaffId(UUID.randomUUID());
        headDoctor.setFullName("Head Doctor");
        headDoctor.setHeadOfDepartment(true);
        headDoctor.setDepartment(department);

        when(doctorRepository.findAllByHeadOfDepartmentIsTrue())
                .thenReturn(List.of(doctor, headDoctor));

        List<HeadDoctorResponse> result = doctorServices.getAllHeadDoctors();

        assertThat(result).hasSize(2);
        verify(doctorRepository).findAllByHeadOfDepartmentIsTrue();
    }

    @Test
    @DisplayName("Get all head doctors when none exist should return empty list")
    void getAllHeadDoctors_empty() {
        when(doctorRepository.findAllByHeadOfDepartmentIsTrue())
                .thenReturn(List.of());

        List<HeadDoctorResponse> result = doctorServices.getAllHeadDoctors();

        assertThat(result).isEmpty();
    }

    // ==================== getDoctorNotInDepartment ====================

    @Test
    @DisplayName("Get doctors not in department should return list")
    void getDoctorNotInDepartment_success() {
        Doctor unassignedDoctor = new Doctor();
        unassignedDoctor.setStaffId(UUID.randomUUID());
        unassignedDoctor.setDepartment(null);

        when(doctorRepository.findByDepartmentIsNullAndDeletedIsFalse())
                .thenReturn(List.of(unassignedDoctor));

        List<Doctor> result = doctorServices.getDoctorNotInDepartment();

        assertThat(result).hasSize(1);
        verify(doctorRepository).findByDepartmentIsNullAndDeletedIsFalse();
    }

    // ==================== getDoctorsByDepartment ====================

    @Test
    @DisplayName("Get doctors by department should return list")
    void getDoctorsByDepartment_success() {
        when(doctorRepository.findDoctorsByDepartmentAndDeletedIsFalse(department))
                .thenReturn(List.of(doctor));

        List<Doctor> result = doctorServices.getDoctorsByDepartment(department);

        assertThat(result).hasSize(1);
        verify(doctorRepository).findDoctorsByDepartmentAndDeletedIsFalse(department);
    }

    // ==================== getPatientStatistics ====================

    @Test
    @DisplayName("Get patient statistics should return data points")
    void getPatientStatistics_success() {
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = LocalDate.now();

        List<Object[]> dataPoints = new ArrayList<>();
        dataPoints.add(new Object[]{LocalDate.now(), 5L});
        when(medicalExaminationRepository
                .countPatientsByCreatedAtBetweenAndDeletedIsFalse(
                        any(Instant.class), any(Instant.class), eq(staffId)))
                .thenReturn(dataPoints);

        PatientStatisticsResponse result = doctorServices.getPatientStatistics(
                startDate, endDate, staffId);

        assertThat(result).isNotNull();
        assertThat(result.dataPoints()).hasSize(1);
        verify(medicalExaminationRepository)
                .countPatientsByCreatedAtBetweenAndDeletedIsFalse(
                        any(Instant.class), any(Instant.class), eq(staffId));
    }

    @Test
    @DisplayName("Get patient statistics with no data should return empty data points")
    void getPatientStatistics_noData() {
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = LocalDate.now();

        when(medicalExaminationRepository
                .countPatientsByCreatedAtBetweenAndDeletedIsFalse(
                        any(Instant.class), any(Instant.class), eq(staffId)))
                .thenReturn(List.of());

        PatientStatisticsResponse result = doctorServices.getPatientStatistics(
                startDate, endDate, staffId);

        assertThat(result.dataPoints()).isEmpty();
    }

    // ==================== getReviews ====================

    @Test
    @DisplayName("Get reviews with existing ratings should return statistics")
    void getReviews_success() {
        Rating rating1 = new Rating();
        rating1.setRatingPoint(5);
        rating1.setReview("Excellent");
        rating1.setDoctor(doctor);

        Rating rating2 = new Rating();
        rating2.setRatingPoint(3);
        rating2.setReview("Good");
        rating2.setDoctor(doctor);

        when(doctorRepository.findById(staffId)).thenReturn(Optional.of(doctor));
        when(ratingRepository.findByDoctorAndDeletedIsFalseOrderByRatingPointDescCreatedAtDesc(doctor))
                .thenReturn(List.of(rating1, rating2));

        RatingStatisticsResponse result = doctorServices.getReviews(staffId);

        assertThat(result).isNotNull();
        assertThat(result.totalRatings()).isEqualTo(2);
        assertThat(result.ratingPoint()).isEqualTo(4.5);
        assertThat(result.ratings()).hasSize(2);
        assertThat(result.ratingStatistics()).containsEntry(5, 1L);
        assertThat(result.ratingStatistics()).containsEntry(3, 1L);
        assertThat(result.ratingStatistics()).containsEntry(4, 0L);
        assertThat(result.ratingStatistics()).containsEntry(2, 0L);
        assertThat(result.ratingStatistics()).containsEntry(1, 0L);
    }

    @Test
    @DisplayName("Get reviews with no ratings should return zeroed statistics")
    void getReviews_noRatings() {
        when(doctorRepository.findById(staffId)).thenReturn(Optional.of(doctor));
        when(ratingRepository.findByDoctorAndDeletedIsFalseOrderByRatingPointDescCreatedAtDesc(doctor))
                .thenReturn(List.of());

        RatingStatisticsResponse result = doctorServices.getReviews(staffId);

        assertThat(result.totalRatings()).isZero();
        assertThat(result.ratings()).isEmpty();
        assertThat(result.ratingStatistics()).containsEntry(5, 0L);
        assertThat(result.ratingStatistics()).containsEntry(4, 0L);
        assertThat(result.ratingStatistics()).containsEntry(3, 0L);
        assertThat(result.ratingStatistics()).containsEntry(2, 0L);
        assertThat(result.ratingStatistics()).containsEntry(1, 0L);
    }

    @Test
    @DisplayName("Get reviews for non-existing doctor should throw NotFoundException")
    void getReviews_doctorNotFound_throwsException() {
        UUID unknownId = UUID.randomUUID();
        when(doctorRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> doctorServices.getReviews(unknownId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Doctor not found");
    }

    // ==================== head doctor list ====================

    private void stubHeadDoctor() {
        doctor.setHeadOfDepartment(true);
        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setStaff(doctor);
        when(jwtTokenProvider.getUserIdFromJwt("tok")).thenReturn(UUID.randomUUID().toString());
        when(accountRepository.findById(any(UUID.class))).thenReturn(Optional.of(account));
        when(doctorRepository.findById(staffId)).thenReturn(Optional.of(doctor));
    }

    @Test
    @DisplayName("Head doctor list total comes from the searched page, not the department count")
    void activeDoctors_totalUsesPage() {
        stubHeadDoctor();
        org.springframework.data.domain.Page<Doctor> page = new org.springframework.data.domain.PageImpl<>(
                List.of(doctor), org.springframework.data.domain.PageRequest.of(0, 5), 1);
        when(doctorRepository.findByFullNameContainingAndDeletedFalseAndDepartment(
                eq("Smith"), eq(department), any())).thenReturn(page);

        var result = doctorServices.getPaginationActiveDoctorsDepartment("Bearer tok", "Smith", 0, 5);

        assertThat(result.total()).isEqualTo(1);
        verify(doctorRepository, never()).countByDeletedFalseAndDepartment(any());
    }

    @Test
    @DisplayName("Negative page and zero limit are clamped to page 0, limit 1")
    void activeDoctors_clampsPaging() {
        stubHeadDoctor();
        when(doctorRepository.findByFullNameContainingAndDeletedFalseAndDepartment(
                eq(""), eq(department), any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of()));

        var result = doctorServices.getPaginationActiveDoctorsDepartment("Bearer tok", "", -1, 0);

        org.mockito.ArgumentCaptor<org.springframework.data.domain.Pageable> captor =
                org.mockito.ArgumentCaptor.forClass(org.springframework.data.domain.Pageable.class);
        verify(doctorRepository).findByFullNameContainingAndDeletedFalseAndDepartment(
                eq(""), eq(department), captor.capture());
        assertThat(captor.getValue()).isEqualTo(org.springframework.data.domain.PageRequest.of(0, 1));
        assertThat(result.page()).isZero();
        assertThat(result.limit()).isEqualTo(1);
    }
}
