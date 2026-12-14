package com.Hospital.api.modules.staff.service;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.rating.dto.response.RatingItemResponse;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.constant.ScheduleType;
import com.Hospital.api.modules.schedule.dto.response.DoctorScheduleItemResponse;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.schedule.entity.TimeSlot;
import com.Hospital.api.modules.staff.dto.response.DoctorItemResponse;
import com.Hospital.api.common.dto.PaginationResponse;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.mockito.ArgumentCaptor;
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
        when(ratingRepository.findByDoctorAndDeletedIsFalse(eq(doctor), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(rating1, rating2), PageRequest.of(0, 20), 2));
        when(ratingRepository.countByRatingPoint(doctor))
                .thenReturn(List.of(ratingPointCount(5, 1), ratingPointCount(3, 1)));

        RatingStatisticsResponse result = doctorServices.getReviews(staffId, 0, 20);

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
    @DisplayName("Reviews are read one page at a time, best first, with statistics over all ratings")
    void getReviews_pagesInTheDatabase() {
        Rating rating = new Rating();
        rating.setRatingPoint(4);
        rating.setDoctor(doctor);
        when(doctorRepository.findById(staffId)).thenReturn(Optional.of(doctor));
        when(ratingRepository.findByDoctorAndDeletedIsFalse(eq(doctor), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(rating), PageRequest.of(2, 1), 41));
        when(ratingRepository.countByRatingPoint(doctor))
                .thenReturn(List.of(ratingPointCount(4, 30), ratingPointCount(5, 11)));

        RatingStatisticsResponse result = doctorServices.getReviews(staffId, 2, 1000);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(ratingRepository).findByDoctorAndDeletedIsFalse(eq(doctor), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(2);
        assertThat(captor.getValue().getPageSize()).isEqualTo(100);
        assertThat(captor.getValue().getSort().getOrderFor("ratingPoint").isDescending()).isTrue();
        assertThat(result.ratings()).hasSize(1);
        assertThat(result.totalRatings()).isEqualTo(41);
        assertThat(result.ratingStatistics()).containsEntry(4, 30L).containsEntry(5, 11L);
    }

    private static RatingRepository.RatingPointCount ratingPointCount(int point, long total) {
        return new RatingRepository.RatingPointCount() {
            public int getRatingPoint() {
                return point;
            }

            public long getTotal() {
                return total;
            }
        };
    }

    @Test
    @DisplayName("Get reviews with no ratings should return zeroed statistics")
    void getReviews_noRatings() {
        when(doctorRepository.findById(staffId)).thenReturn(Optional.of(doctor));
        when(ratingRepository.findByDoctorAndDeletedIsFalse(eq(doctor), any(Pageable.class)))
                .thenReturn(Page.empty());
        when(ratingRepository.countByRatingPoint(doctor)).thenReturn(List.of());

        RatingStatisticsResponse result = doctorServices.getReviews(staffId, 0, 20);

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

        assertThatThrownBy(() -> doctorServices.getReviews(unknownId, 0, 20))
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

    // ==================== getMedicalExaminationDoctors ====================

    private record TestRating(UUID doctorId, int ratingPoint, String review, Instant createdAt,
                              boolean deleted, String patientName) implements RatingRepository.DoctorRating {
        public UUID getDoctorId() { return doctorId; }
        public int getRatingPoint() { return ratingPoint; }
        public String getReview() { return review; }
        public Instant getCreatedAt() { return createdAt; }
        public boolean isDeleted() { return deleted; }
        public String getPatientName() { return patientName; }
    }

    private static TimeSlot timeSlot(DoctorSchedule schedule, int timeId, int currentSlot, boolean deleted) {
        TimeSlot slot = new TimeSlot(schedule, 10, 1, timeId);
        slot.setCurrentSlot(currentSlot);
        slot.setDeleted(deleted);
        return slot;
    }

    private static DoctorSchedule schedule(Doctor owner, LocalDate date, ScheduleSession session,
                                           Room room, MedicalService service) {
        DoctorSchedule schedule = new DoctorSchedule();
        schedule.setDoctorScheduleId(UUID.randomUUID());
        schedule.setDoctor(owner);
        schedule.setDate(date);
        schedule.setScheduleSession(session);
        schedule.setRoom(room);
        schedule.setMedicalService(service);
        return schedule;
    }

    @Test
    @DisplayName("Doctor list loads schedules and ratings for the whole page at once and keeps the item content")
    void medicalExaminationDoctors_batchesSchedulesAndRatings() {
        Doctor second = new Doctor();
        second.setStaffId(UUID.randomUUID());
        second.setFullName("Dr. Jones");
        second.setDegree(Degree.BS);
        second.setRating(3.0);
        second.setDepartment(department);

        Room room = new Room();
        room.setRoomName("A101");
        MedicalService service = new MedicalService();
        service.setServiceName("General check");
        service.setPrice(200000);

        LocalDate tomorrow = LocalDate.now().plusDays(1);
        DoctorSchedule first = schedule(doctor, tomorrow, ScheduleSession.MORNING, room, service);
        first.getTimeSlots().addAll(List.of(
                timeSlot(first, 3, 2, false), timeSlot(first, 1, 5, false), timeSlot(first, 2, 0, true)));
        DoctorSchedule later = schedule(doctor, tomorrow.plusDays(1), ScheduleSession.AFTERNOON, null, service);
        DoctorSchedule secondSchedule = schedule(second, tomorrow, ScheduleSession.MORNING, room, service);
        secondSchedule.getTimeSlots().add(timeSlot(secondSchedule, 4, 1, false));

        Instant ratedAt = Instant.parse("2026-01-02T03:04:05Z");
        List<RatingRepository.DoctorRating> ratings = List.of(
                new TestRating(staffId, 5, "Great", ratedAt, false, "Patient A"),
                new TestRating(second.getStaffId(), 2, "Slow", ratedAt, false, null),
                new TestRating(staffId, 1, "Old", ratedAt, true, "Patient B"),
                new TestRating(staffId, 4, null, ratedAt, false, "Patient C"));

        when(departmentServices.getDepartmentById(1)).thenReturn(department);
        when(doctorRepository.findDoctorsForBooking(eq(""), isNull(), eq("Cardiology"), any(LocalDate.class),
                eq(ScheduleType.EXAMINATION), eq(org.springframework.data.domain.PageRequest.of(0, 10))))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(doctor, second),
                        org.springframework.data.domain.PageRequest.of(0, 10), 2));
        when(doctorScheduleRepository.findValidSchedulesForBooking(
                eq(List.of(staffId, second.getStaffId())), any(LocalDate.class), eq(ScheduleType.EXAMINATION)))
                .thenReturn(List.of(first, secondSchedule, later));
        when(ratingRepository.findDoctorRatings(List.of(staffId, second.getStaffId()))).thenReturn(ratings);

        PaginationResponse<DoctorItemResponse> result =
                doctorServices.getMedicalExaminationDoctors("", 1, null, 1, 10);

        assertThat(result.totalItems()).isEqualTo(2);
        assertThat(result.totalPages()).isEqualTo(1);
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.limit()).isEqualTo(10);

        DoctorItemResponse smith = result.items().get(0);
        assertThat(smith).isEqualTo(new DoctorItemResponse(
                staffId, "Dr. Smith", null, null, Degree.BS, "Cardiology",
                List.of(
                        new DoctorScheduleItemResponse(first.getDoctorScheduleId(), "A101", "General check",
                                tomorrow, ScheduleSession.MORNING, List.of(
                                new DoctorScheduleItemResponse.TimeSlotItem(
                                        "1-" + first.getDoctorScheduleId(), 1, 10, 5),
                                new DoctorScheduleItemResponse.TimeSlotItem(
                                        "3-" + first.getDoctorScheduleId(), 3, 10, 2))),
                        new DoctorScheduleItemResponse(later.getDoctorScheduleId(), null, "General check",
                                tomorrow.plusDays(1), ScheduleSession.AFTERNOON, List.of())),
                200000, 4.5, 2,
                List.of(new RatingItemResponse(5, "Great", ratedAt, "Patient A"),
                        new RatingItemResponse(1, "Old", ratedAt, "Patient B"),
                        new RatingItemResponse(4, null, ratedAt, "Patient C"))));

        DoctorItemResponse jones = result.items().get(1);
        assertThat(jones.doctorName()).isEqualTo("Dr. Jones");
        assertThat(jones.rating()).isEqualTo(3.0);
        assertThat(jones.totalRating()).isEqualTo(1);
        assertThat(jones.ratings()).containsExactly(new RatingItemResponse(2, "Slow", ratedAt, null));
        assertThat(jones.doctorSchedules()).singleElement()
                .satisfies(item -> assertThat(item.timeSlots()).extracting(DoctorScheduleItemResponse.TimeSlotItem::timeId)
                        .containsExactly(4));

        verify(doctorScheduleRepository, times(1)).findValidSchedulesForBooking(anyCollection(), any(), any());
        verify(ratingRepository, times(1)).findDoctorRatings(anyCollection());
        verify(ratingRepository, never()).countByDoctorAndDeletedIsFalse(any());
    }

    @Test
    @DisplayName("Doctor list with an empty page runs no schedule or rating query")
    void medicalExaminationDoctors_emptyPage() {
        when(doctorRepository.findDoctorsForBooking(eq("x"), isNull(), eq(""), any(LocalDate.class),
                eq(ScheduleType.EXAMINATION), any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of()));

        PaginationResponse<DoctorItemResponse> result =
                doctorServices.getMedicalExaminationDoctors("x", null, null, 1, 10);

        assertThat(result.items()).isEmpty();
        verifyNoInteractions(doctorScheduleRepository, ratingRepository);
    }
}
