package com.Hospital.api.modules.statistics.service.impl;

import com.Hospital.api.common.dto.DataPoint;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.examination.constant.MedicalExamState;
import com.Hospital.api.modules.examination.repository.MedicalExaminationRepository;
import com.Hospital.api.modules.inpatient.repository.HospitalAdmissionRepository;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.repository.DepartmentRepository;
import com.Hospital.api.modules.organization.service.IDepartmentServices;
import com.Hospital.api.modules.patient.repository.PatientRepository;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.repository.DoctorRepository;
import com.Hospital.api.modules.staff.repository.NurseRepository;
import com.Hospital.api.modules.statistics.dto.response.BookingStatisticsResponse;
import com.Hospital.api.modules.statistics.dto.response.DepartmentStatisticsResponse;
import com.Hospital.api.modules.statistics.dto.response.DoctorItemStatisticsResponse;
import com.Hospital.api.modules.statistics.dto.response.HomeStatisticsResponse;
import com.Hospital.api.modules.statistics.dto.response.PieChartItemResponse;
import com.Hospital.api.modules.statistics.dto.response.RevenueStatisticsByDepartmentResponse;
import com.Hospital.api.modules.statistics.dto.response.RevenueStatisticsResponse;
import com.Hospital.api.modules.statistics.dto.response.TotalStatisticsByDepartmentResponse;
import com.Hospital.api.modules.statistics.dto.response.TotalStatisticsResponse;
import com.Hospital.api.modules.statistics.service.IStatisticsServices;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class StatisticsServicesImpl implements IStatisticsServices {

    // TODO: move to a Clock bean so tests can control "today" and the zone lives in one place.
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter LABEL_FORMAT = DateTimeFormatter.ofPattern("dd/MM");

    private final DepartmentRepository departmentRepository;
    private final BookingRepository bookingRepository;
    private final PatientRepository patientRepository;
    private final TransactionRepository transactionRepository;
    private final DoctorRepository doctorRepository;
    private final NurseRepository nurseRepository;
    private final MedicalExaminationRepository medicalExaminationRepository;
    private final HospitalAdmissionRepository hospitalAdmissionRepository;
    private final IDepartmentServices departmentServices;

    public StatisticsServicesImpl(DepartmentRepository departmentRepository,
                                  BookingRepository bookingRepository,
                                  PatientRepository patientRepository,
                                  TransactionRepository transactionRepository,
                                  DoctorRepository doctorRepository,
                                  NurseRepository nurseRepository,
                                  MedicalExaminationRepository medicalExaminationRepository,
                                  HospitalAdmissionRepository hospitalAdmissionRepository,
                                  IDepartmentServices departmentServices) {
        this.departmentRepository = departmentRepository;
        this.bookingRepository = bookingRepository;
        this.patientRepository = patientRepository;
        this.transactionRepository = transactionRepository;
        this.doctorRepository = doctorRepository;
        this.nurseRepository = nurseRepository;
        this.medicalExaminationRepository = medicalExaminationRepository;
        this.hospitalAdmissionRepository = hospitalAdmissionRepository;
        this.departmentServices = departmentServices;
    }

    @Override
    public TotalStatisticsResponse getStatistics() {
        List<Object[]> bookingsPerDepartment =
                bookingRepository.findTop5DepartmentsWithBookingsCount(PageRequest.of(0, 5));

        List<DepartmentStatisticsResponse> topDepartments = new ArrayList<>();
        for (Object[] row : bookingsPerDepartment) {
            Department department = (Department) row[0];
            long totalBookings = (Long) row[1];
            Doctor headDoctor = doctorRepository
                    .findByDepartmentAndHeadOfDepartmentIsTrue(department)
                    .orElse(null);

            topDepartments.add(new DepartmentStatisticsResponse(
                    department.getDepartmentId(),
                    department.getDepartmentName(),
                    headDoctor != null ? headDoctor.getStaffId() : null,
                    headDoctor != null ? headDoctor.getFullName() : null,
                    totalBookings
            ));
        }

        List<PieChartItemResponse> paymentMethodStatistics = List.of(
                getPaymentMethodCount(1, "VNPAY"),
                getPaymentMethodCount(2, "CASH"),
                getPaymentMethodCount(3, "MOMO"),
                getPaymentMethodCount(4, "WALLET")
        );

        return new TotalStatisticsResponse(
                topDepartments,
                patientRepository.count(),
                departmentRepository.count(),
                paymentMethodStatistics
        );
    }

    @Override
    public TotalStatisticsByDepartmentResponse getStatisticsByDepartment(int departmentId) {
        Department department = departmentServices.getDepartmentById(departmentId);

        List<DoctorItemStatisticsResponse> topDoctors = new ArrayList<>();
        for (Doctor doctor : doctorRepository.findTop5DoctorsByDepartment(department.getDepartmentId())) {
            long totalBookings = medicalExaminationRepository
                    .countByDeletedIsFalseAndStateInAndDoctorSchedule_Doctor(
                            Arrays.asList(MedicalExamState.DONE, MedicalExamState.PROCESSING),
                            doctor);
            topDoctors.add(DoctorItemStatisticsResponse.from(doctor, totalBookings));
        }

        topDoctors.sort(Comparator.comparingDouble(DoctorItemStatisticsResponse::rating)
                .thenComparingLong(DoctorItemStatisticsResponse::totalBookings).reversed());

        // Distinct patients seen (outpatient) or admitted (inpatient) in this department.
        Set<UUID> departmentPatientIds = new HashSet<>(
                medicalExaminationRepository.findDistinctPatientIdsByDepartment(department.getDepartmentId()));
        departmentPatientIds.addAll(
                hospitalAdmissionRepository.findDistinctPatientIdsByDepartment(department.getDepartmentId()));

        return new TotalStatisticsByDepartmentResponse(
                topDoctors,
                departmentPatientIds.size(),
                doctorRepository.countByDepartmentAndDeletedIsFalse(department),
                nurseRepository.countByDepartmentAndDeletedIsFalse(department)
        );
    }

    @Override
    public RevenueStatisticsResponse getRevenueStatistics(LocalDate startDate, LocalDate endDate) {
        Instant start = startOfDay(startDate);
        Instant end = endOfDay(endDate);

        List<Transaction> all = transactionRepository.findByCreatedAtBetweenAndPaymentTypeInAndStatus(
                start, end,
                List.of(PaymentType.BOOKING, PaymentType.MEDICAL_TEST, PaymentType.ADVANCE_FEE),
                TransactionStatus.SUCCESS);
        List<Transaction> tests = transactionRepository.findByCreatedAtBetweenAndPaymentTypeInAndStatus(
                start, end, List.of(PaymentType.MEDICAL_TEST), TransactionStatus.SUCCESS);
        List<Transaction> bookings = transactionRepository.findByCreatedAtBetweenAndPaymentTypeInAndStatus(
                start, end, List.of(PaymentType.BOOKING, PaymentType.ADVANCE_FEE), TransactionStatus.SUCCESS);

        Map<LocalDate, Double> totalByDate = sumByDate(all);
        Map<LocalDate, Double> testByDate = sumByDate(tests);
        Map<LocalDate, Double> bookingByDate = sumByDate(bookings);

        List<RevenueStatisticsResponse.Point> points = totalByDate.keySet().stream()
                .map(date -> new RevenueStatisticsResponse.Point(
                        date.format(LABEL_FORMAT),
                        toThousands(totalByDate.get(date)),
                        toThousands(bookingByDate.getOrDefault(date, 0.0)),
                        toThousands(testByDate.getOrDefault(date, 0.0))
                ))
                .collect(Collectors.toList());

        return new RevenueStatisticsResponse(points);
    }

    @Override
    public RevenueStatisticsByDepartmentResponse getRevenueStatisticsByDepartment(
            int departmentId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        Instant start = startOfDay(startDate);
        Instant end = endOfDay(endDate);

        List<Booking> examinations = bookingRepository.findSuccessfulBookingsWithinDateRangeAndByDepartment(
                start, end, TransactionStatus.SUCCESS, departmentId);

        Map<LocalDate, Double> examinationByDate = examinations.stream()
                .collect(Collectors.groupingBy(
                        booking -> toDate(booking.getTransaction().getCreatedAt()),
                        TreeMap::new,
                        Collectors.summingDouble(booking -> toDouble(booking.getServicePrice()))
                ));

        List<Transaction> admissionTransactions = transactionRepository
                .findByStatusAndHospitalAdmissionIsNotNullAndHospitalAdmission_Department_DepartmentIdAndCreatedAtBetweenOrderByCreatedAtAsc(
                        TransactionStatus.SUCCESS, departmentId, start, end);
        Map<LocalDate, Double> admissionByDate = sumByDate(admissionTransactions);

        TreeSet<LocalDate> dates = new TreeSet<>(examinationByDate.keySet());
        dates.addAll(admissionByDate.keySet());

        List<RevenueStatisticsByDepartmentResponse.Point> points = dates.stream()
                .map(date -> {
                    double examination = examinationByDate.getOrDefault(date, 0.0);
                    double admission = admissionByDate.getOrDefault(date, 0.0);
                    return new RevenueStatisticsByDepartmentResponse.Point(
                            date.format(LABEL_FORMAT),
                            toThousands(examination + admission),
                            toThousands(examination),
                            toThousands(admission)
                    );
                })
                .collect(Collectors.toList());

        return new RevenueStatisticsByDepartmentResponse(points);
    }

    @Override
    public HomeStatisticsResponse getHomeStatistics() {
        return new HomeStatisticsResponse(
                doctorRepository.countByDeletedFalse(),
                departmentRepository.countByDeletedFalse()
        );
    }

    @Override
    public BookingStatisticsResponse getBookingStatistics(LocalDate startDate, LocalDate endDate) {
        return toBookingStatistics(bookingRepository.countBookingsByCreatedAtBetweenAndDeletedIsFalse(
                startOfDay(startDate), endOfDay(endDate)));
    }

    @Override
    public BookingStatisticsResponse getBookingStatisticsByDepartment(
            int departmentId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        return toBookingStatistics(bookingRepository.countBookingsByCreatedAtBetweenAndDepartmentAndDeletedIsFalse(
                startOfDay(startDate), endOfDay(endDate), departmentId));
    }

    private BookingStatisticsResponse toBookingStatistics(List<Object[]> rows) {
        return new BookingStatisticsResponse(rows.stream()
                .map(row -> new DataPoint(toLocalDate(row[0]).format(LABEL_FORMAT), (Long) row[1]))
                .collect(Collectors.toList()));
    }

    private PieChartItemResponse getPaymentMethodCount(int id, String paymentMethod) {
        // Cash payments are stored with no payment method.
        String storedMethod = Objects.equals(paymentMethod, "CASH") ? null : paymentMethod;
        long count = transactionRepository.countByPaymentMethod(storedMethod);

        String label;
        if (Objects.equals(paymentMethod, "MOMO")) {
            label = "Momo";
        } else if (Objects.equals(paymentMethod, "CASH")) {
            label = "Tiền mặt";
        } else if (Objects.equals(paymentMethod, "WALLET")) {
            label = "Ví điện tử";
        } else {
            label = "VNPay";
        }
        return new PieChartItemResponse(id, count, label);
    }

    private Map<LocalDate, Double> sumByDate(List<Transaction> transactions) {
        return transactions.stream().collect(Collectors.groupingBy(
                transaction -> toDate(transaction.getCreatedAt()),
                TreeMap::new,
                Collectors.summingDouble(transaction -> toDouble(transaction.getAmount()))
        ));
    }

    /** Amounts are reported in thousands, rounded, as in the original. */
    private double toThousands(double amount) {
        return Math.round(amount / 1000);
    }

    private Instant startOfDay(LocalDate date) {
        return date.atStartOfDay(ZONE).toInstant();
    }

    /** Last millisecond of the day, so the end date is fully included. */
    private Instant endOfDay(LocalDate date) {
        return date.plusDays(1).atStartOfDay(ZONE).toInstant().minusMillis(1);
    }

    private LocalDate toDate(Instant instant) {
        return instant.atZone(ZONE).toLocalDate();
    }

    private double toDouble(BigDecimal value) {
        return value == null ? 0.0 : value.doubleValue();
    }

    /** The CAST(... AS DATE) queries may return LocalDate or java.sql.Date depending on the driver. */
    private LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        if (value instanceof Instant instant) {
            return toDate(instant);
        }
        throw new IllegalStateException("Unexpected date type: " + value);
    }
}
