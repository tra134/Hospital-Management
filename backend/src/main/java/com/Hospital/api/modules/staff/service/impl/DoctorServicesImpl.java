package com.Hospital.api.modules.staff.service.impl;

import com.Hospital.api.modules.staff.dto.response.ActiveDoctorResponse;
import com.Hospital.api.modules.staff.dto.response.FilteredActiveDoctorsResponse;
import com.Hospital.api.common.dto.DataPoint;
import com.Hospital.api.modules.statistics.dto.response.PatientStatisticsResponse;
import com.Hospital.api.modules.statistics.dto.response.RatingStatisticsResponse;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.rating.entity.Rating;
import com.Hospital.api.modules.account.repository.AccountRepository;
import com.Hospital.api.modules.staff.repository.DoctorRepository;
import com.Hospital.api.modules.schedule.repository.DoctorScheduleRepository;
import com.Hospital.api.modules.examination.repository.MedicalExaminationRepository;
import com.Hospital.api.modules.rating.repository.RatingRepository;
import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.modules.schedule.constant.ScheduleType;
import com.Hospital.api.modules.staff.dto.response.DoctorItemResponse;
import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.rating.dto.response.RatingItemResponse;
import com.Hospital.api.modules.staff.dto.response.HeadDoctorResponse;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.security.JwtTokenProvider;
import com.Hospital.api.modules.organization.service.IDepartmentServices;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DoctorServicesImpl implements IDoctorServices {
    private static final int MAX_REVIEW_LIMIT = 100;


    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository doctorScheduleRepository;
    private final MedicalExaminationRepository medicalExaminationRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final AccountRepository accountRepository;
    private final RatingRepository ratingRepository;
    private final IDepartmentServices departmentServices;

    public DoctorServicesImpl(
            DoctorRepository doctorRepository,
            DoctorScheduleRepository doctorScheduleRepository,
            JwtTokenProvider jwtTokenProvider,
            AccountRepository accountRepository,
            RatingRepository ratingRepository,
            IDepartmentServices departmentServices,
            MedicalExaminationRepository medicalExaminationRepository
    ) {
        this.doctorRepository = doctorRepository;
        this.doctorScheduleRepository = doctorScheduleRepository;
        this.jwtTokenProvider = jwtTokenProvider;
        this.accountRepository = accountRepository;
        this.departmentServices = departmentServices;
        this.medicalExaminationRepository = medicalExaminationRepository;
        this.ratingRepository = ratingRepository;
    }

    @Override
    public boolean deleteHeadDoctor(UUID staffId) {
        Doctor doctor = getDoctorById(staffId);
        doctor.setHeadOfDepartment(false);
        doctorRepository.save(doctor);
        return true;
    }

    @Override
    public Doctor getDoctorById(UUID staffId) {
        return doctorRepository.findById(staffId)
                .orElseThrow(() -> new NotFoundException("Doctor not found"));
    }

    @Override
    public List<Doctor> getDoctorNotInDepartment() {
        return doctorRepository.findByDepartmentIsNullAndDeletedIsFalse();
    }

    @Override
    public Doctor getDoctorByToken(String token) {
        token = token.substring(7); // Remove "Bearer "

        UUID userId = UUID.fromString(jwtTokenProvider.getUserIdFromJwt(token));
        Account account = accountRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Account not found"));
        if (account.isDeleted()) {
            throw new NotFoundException("Account not found");
        }
        if (account.getStaff() == null) {
            throw new NotFoundException("Doctor not found");
        }

        Doctor doctor = doctorRepository.findById(account.getStaff().getStaffId())
                .orElseThrow(() -> new NotFoundException("Doctor not found"));
        if (doctor.isDeleted()) {
            throw new NotFoundException("Doctor not found");
        }

        return doctor;
    }

    @Override
    public FilteredActiveDoctorsResponse getPaginationActiveDoctorsDepartment(
            String authorization,
            String search,
            int page,
            int limit
    ) {
        Doctor headDoctor = getDoctorByToken(authorization);
        if (!headDoctor.isHeadOfDepartment()) {
            throw new NotFoundException("You are not head of department");
        }

        Department department = headDoctor.getDepartment();
        int safePage = Math.max(page, 0);
        int safeLimit = Math.max(limit, 1);
        Pageable pageable = PageRequest.of(safePage, safeLimit);
        Page<Doctor> doctorPage = doctorRepository
                .findByFullNameContainingAndDeletedFalseAndDepartment(search, department, pageable);

        List<ActiveDoctorResponse> filteredDoctors = doctorPage.getContent().stream()
                .map(ActiveDoctorResponse::from)
                .toList();

        return new FilteredActiveDoctorsResponse(
                filteredDoctors,
                doctorPage.getTotalElements(),
                safePage,
                safeLimit
        );
    }

    @Override
    public PaginationResponse<DoctorItemResponse> getMedicalExaminationDoctors(
            String fullName,
            Integer departmentId,
            Degree degree,
            int page,
            int limit
    ) {
        int safePage = Math.max(page - 1, 0);
        int safeLimit = Math.max(limit, 1);
        Pageable pageable = PageRequest.of(safePage, safeLimit);
        Department department = departmentId == null ? null : departmentServices.getDepartmentById(departmentId);
        String departmentName = department == null ? "" : department.getDepartmentName();

        LocalDate today = LocalDate.now(DateCommon.ZONE);
        Page<Doctor> doctors = doctorRepository.findDoctorsForBooking(
                fullName, degree, departmentName, today, ScheduleType.EXAMINATION, pageable
        );

        // Load schedules and ratings for the whole page in one query each, not one per doctor.
        List<UUID> doctorIds = doctors.getContent().stream().map(Doctor::getStaffId).toList();
        List<DoctorItemResponse> results = List.of();
        if (!doctorIds.isEmpty()) {
            Map<UUID, List<DoctorSchedule>> schedulesByDoctor = doctorScheduleRepository
                    .findValidSchedulesForBooking(doctorIds, today, ScheduleType.EXAMINATION).stream()
                    .collect(Collectors.groupingBy(schedule -> schedule.getDoctor().getStaffId()));
            Map<UUID, List<RatingRepository.DoctorRating>> ratingsByDoctor = ratingRepository
                    .findDoctorRatings(doctorIds).stream()
                    .collect(Collectors.groupingBy(RatingRepository.DoctorRating::getDoctorId));

            results = doctors.getContent().stream()
                    .map(doctor -> {
                        List<DoctorSchedule> doctorSchedules =
                                schedulesByDoctor.getOrDefault(doctor.getStaffId(), List.of());
                        List<RatingRepository.DoctorRating> ratings =
                                ratingsByDoctor.getOrDefault(doctor.getStaffId(), List.of());
                        double price = doctorSchedules.get(0).getMedicalService().getPrice();
                        // The list shows every rating, but the total counts only non-deleted ones.
                        long totalRating = ratings.stream().filter(rating -> !rating.isDeleted()).count();
                        List<RatingItemResponse> ratingItems = ratings.stream()
                                .map(rating -> new RatingItemResponse(rating.getRatingPoint(), rating.getReview(),
                                        rating.getCreatedAt(), rating.getPatientName()))
                                .toList();
                        return DoctorItemResponse.from(doctor, doctorSchedules, price, totalRating, ratingItems);
                    })
                    .toList();
        }

        return PaginationResponse.<DoctorItemResponse>builder()
                .totalPages(doctors.getTotalPages())
                .totalItems((int) doctors.getTotalElements())
                .page(page)
                .limit(safeLimit)
                .items(results)
                .build();
    }

    @Override
    public Doctor findHeadDoctor(Department department) {
        return doctorRepository.findByDepartmentAndHeadOfDepartmentIsTrue(department).orElse(null);
    }

    @Override
    public List<HeadDoctorResponse> getAllHeadDoctors() {
        return doctorRepository.findAllByHeadOfDepartmentIsTrue().stream()
                .map(HeadDoctorResponse::from)
                .toList();
    }

    @Override
    public PatientStatisticsResponse getPatientStatistics(LocalDate startDate,
                                                          LocalDate endDate,
                                                          UUID staffId) {
        // Inclusive range: start of the first day up to the last millisecond of the last day.
        Instant from = startDate.atStartOfDay(DateCommon.ZONE).toInstant();
        Instant to = endDate.plusDays(1).atStartOfDay(DateCommon.ZONE).toInstant().minusMillis(1);

        List<Object[]> patients = medicalExaminationRepository.countPatientsByCreatedAtBetweenAndDeletedIsFalse(
                from, to, staffId
        );

        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM");

        List<DataPoint> dataPoints = patients.stream()
                .map(entry -> new DataPoint(
                        toLocalDate(entry[0]).format(dateFormat),
                        (Long) entry[1]
                ))
                .toList();

        return new PatientStatisticsResponse(dataPoints);
    }

    private static LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate localDate) return localDate;
        if (value instanceof java.sql.Date sqlDate) return sqlDate.toLocalDate();
        throw new IllegalStateException("Unexpected date type: " + value.getClass());
    }

    @Override
    public RatingStatisticsResponse getReviews(UUID staffId, int page, int limit) {
        Doctor doctor = getDoctorById(staffId);
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(limit, 1), MAX_REVIEW_LIMIT),
                Sort.by(Sort.Order.desc("ratingPoint"), Sort.Order.desc("createdAt")));
        Page<Rating> ratings = ratingRepository.findByDoctorAndDeletedIsFalse(doctor, pageable);

        Map<Integer, Long> ratingStatistics = new TreeMap<>(Comparator.reverseOrder());
        for (int i = 1; i <= 5; i++) {
            ratingStatistics.put(i, 0L);
        }

        ratingRepository.countByRatingPoint(doctor)
                .forEach(row -> ratingStatistics.merge(row.getRatingPoint(), row.getTotal(), Long::sum));

        List<RatingItemResponse> ratingResponse = ratings.stream()
                .map(RatingItemResponse::from)
                .toList();

        return new RatingStatisticsResponse(ratingResponse, ratings.getTotalElements(), doctor.getRating(),
                ratingStatistics);
    }

    @Override
    public List<Doctor> getDoctorsByDepartment(Department department) {
        return doctorRepository.findDoctorsByDepartmentAndDeletedIsFalse(department);
    }
}