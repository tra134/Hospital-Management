package com.Hospital.api.modules.statistics.service;

import com.Hospital.api.common.dto.DataPoint;
import com.Hospital.api.modules.booking.repository.BookingRepository;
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
import com.Hospital.api.modules.statistics.dto.response.DoctorItemStatisticsResponse;
import com.Hospital.api.modules.statistics.dto.response.HomeStatisticsResponse;
import com.Hospital.api.modules.statistics.dto.response.RevenueStatisticsResponse;
import com.Hospital.api.modules.statistics.dto.response.TotalStatisticsByDepartmentResponse;
import com.Hospital.api.modules.statistics.dto.response.TotalStatisticsResponse;
import com.Hospital.api.modules.statistics.service.impl.StatisticsServicesImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatisticsServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private DoctorRepository doctorRepository;
    @Mock
    private NurseRepository nurseRepository;
    @Mock
    private MedicalExaminationRepository medicalExaminationRepository;
    @Mock
    private HospitalAdmissionRepository hospitalAdmissionRepository;
    @Mock
    private IDepartmentServices departmentServices;

    @InjectMocks
    private StatisticsServicesImpl statisticsServices;

    private Transaction transaction(String date, int hour, String amount) {
        Transaction transaction = new Transaction();
        transaction.setCreatedAt(LocalDate.parse(date).atTime(hour, 0).atZone(ZONE).toInstant());
        transaction.setAmount(new BigDecimal(amount));
        return transaction;
    }

    @Test
    @DisplayName("Home statistics counts only non-deleted doctors and departments")
    void homeStatistics() {
        when(doctorRepository.countByDeletedFalse()).thenReturn(7L);
        when(departmentRepository.countByDeletedFalse()).thenReturn(3L);

        HomeStatisticsResponse result = statisticsServices.getHomeStatistics();

        assertThat(result.totalDoctors()).isEqualTo(7);
        assertThat(result.totalDepartments()).isEqualTo(3);
    }

    @Test
    @DisplayName("Revenue range covers the whole end date in the hospital time zone")
    void revenueRangeCoversEndDate() {
        when(transactionRepository.findByCreatedAtBetweenAndPaymentTypeInAndStatus(
                any(), any(), anyList(), eq(TransactionStatus.SUCCESS)))
                .thenReturn(Collections.emptyList());

        statisticsServices.getRevenueStatistics(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 3));

        ArgumentCaptor<Instant> start = ArgumentCaptor.forClass(Instant.class);
        ArgumentCaptor<Instant> end = ArgumentCaptor.forClass(Instant.class);
        verify(transactionRepository, org.mockito.Mockito.atLeastOnce())
                .findByCreatedAtBetweenAndPaymentTypeInAndStatus(
                        start.capture(), end.capture(), anyList(), eq(TransactionStatus.SUCCESS));

        assertThat(start.getValue()).isEqualTo(LocalDate.of(2026, 11, 1).atStartOfDay(ZONE).toInstant());
        assertThat(end.getValue())
                .isEqualTo(LocalDate.of(2026, 11, 4).atStartOfDay(ZONE).toInstant().minusMillis(1));
    }

    @Test
    @DisplayName("Revenue is grouped by day, sorted, shown in thousands, with per-type split")
    void revenueGroupedByDay() {
        Transaction later = transaction("2026-11-02", 9, "200000");
        Transaction earlierBooking = transaction("2026-11-01", 10, "100000");
        Transaction earlierTest = transaction("2026-11-01", 15, "50000");
        earlierBooking.setPaymentType(PaymentType.BOOKING);
        earlierTest.setPaymentType(PaymentType.MEDICAL_TEST);
        later.setPaymentType(PaymentType.BOOKING);

        when(transactionRepository.findByCreatedAtBetweenAndPaymentTypeInAndStatus(
                any(), any(),
                eq(List.of(PaymentType.BOOKING, PaymentType.MEDICAL_TEST, PaymentType.ADVANCE_FEE)),
                eq(TransactionStatus.SUCCESS)))
                .thenReturn(List.of(later, earlierBooking, earlierTest));
        when(transactionRepository.findByCreatedAtBetweenAndPaymentTypeInAndStatus(
                any(), any(), eq(List.of(PaymentType.MEDICAL_TEST)), eq(TransactionStatus.SUCCESS)))
                .thenReturn(List.of(earlierTest));
        when(transactionRepository.findByCreatedAtBetweenAndPaymentTypeInAndStatus(
                any(), any(), eq(List.of(PaymentType.BOOKING, PaymentType.ADVANCE_FEE)),
                eq(TransactionStatus.SUCCESS)))
                .thenReturn(List.of(later, earlierBooking));

        RevenueStatisticsResponse result = statisticsServices
                .getRevenueStatistics(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2));

        assertThat(result.dataPoints()).containsExactly(
                new RevenueStatisticsResponse.Point("01/11", 150.0, 100.0, 50.0),
                new RevenueStatisticsResponse.Point("02/11", 200.0, 200.0, 0.0));
    }

    @Test
    @DisplayName("Booking statistics accepts LocalDate and java.sql.Date rows")
    void bookingStatisticsLabels() {
        when(bookingRepository.countBookingsByCreatedAtBetweenAndDeletedIsFalse(any(), any()))
                .thenReturn(List.of(
                        new Object[]{LocalDate.of(2026, 11, 1), 4L},
                        new Object[]{java.sql.Date.valueOf("2026-11-02"), 6L}));

        BookingStatisticsResponse result = statisticsServices
                .getBookingStatistics(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2));

        assertThat(result.dataPoints()).containsExactly(
                new DataPoint("01/11", 4L),
                new DataPoint("02/11", 6L));
    }

    @Test
    @DisplayName("Cash payments are counted as transactions with no payment method")
    void paymentMethodCounts() {
        when(bookingRepository.findTop5DepartmentsWithBookingsCount(any())).thenReturn(Collections.emptyList());
        when(patientRepository.count()).thenReturn(10L);
        when(departmentRepository.count()).thenReturn(2L);
        when(transactionRepository.countByPaymentMethod("VNPAY")).thenReturn(1L);
        when(transactionRepository.countByPaymentMethod(null)).thenReturn(2L);
        when(transactionRepository.countByPaymentMethod("MOMO")).thenReturn(3L);
        when(transactionRepository.countByPaymentMethod("WALLET")).thenReturn(4L);

        TotalStatisticsResponse result = statisticsServices.getStatistics();

        assertThat(result.totalPatients()).isEqualTo(10);
        assertThat(result.totalDepartments()).isEqualTo(2);
        assertThat(result.paymentMethodStatistics()).extracting("value").containsExactly(1L, 2L, 3L, 4L);
        assertThat(result.paymentMethodStatistics()).extracting("label")
                .containsExactly("VNPay", "Tiền mặt", "Momo", "Ví điện tử");
    }

    @Test
    @DisplayName("Top departments include the head doctor and booking count")
    void topDepartments() {
        Department department = new Department();
        department.setDepartmentId(5);
        department.setDepartmentName("Cardiology");
        Doctor head = new Doctor();
        head.setStaffId(UUID.randomUUID());
        head.setFullName("Dr Head");

        when(bookingRepository.findTop5DepartmentsWithBookingsCount(any()))
                .thenReturn(Collections.singletonList(new Object[]{department, 12L}));
        when(doctorRepository.findByDepartmentAndHeadOfDepartmentIsTrue(department))
                .thenReturn(java.util.Optional.of(head));

        TotalStatisticsResponse result = statisticsServices.getStatistics();

        assertThat(result.topDepartments()).hasSize(1);
        assertThat(result.topDepartments().get(0).departmentName()).isEqualTo("Cardiology");
        assertThat(result.topDepartments().get(0).headDoctorName()).isEqualTo("Dr Head");
        assertThat(result.topDepartments().get(0).totalBookings()).isEqualTo(12);
    }

    @Test
    @DisplayName("Department statistics rank doctors by rating, then by patients")
    void departmentTopDoctorsSorted() {
        Department department = new Department();
        department.setDepartmentId(5);
        Doctor low = doctor("Low", 3.0);
        Doctor high = doctor("High", 4.8);

        when(departmentServices.getDepartmentById(5)).thenReturn(department);
        when(doctorRepository.findTop5DoctorsByDepartment(5)).thenReturn(List.of(low, high));
        when(medicalExaminationRepository.countByDeletedIsFalseAndStateInAndDoctorSchedule_Doctor(anyList(), any()))
                .thenReturn(2L);
        when(doctorRepository.countByDepartmentAndDeletedIsFalse(department)).thenReturn(4L);
        when(nurseRepository.countByDepartmentAndDeletedIsFalse(department)).thenReturn(6L);

        TotalStatisticsByDepartmentResponse result = statisticsServices.getStatisticsByDepartment(5);

        assertThat(result.topDoctors()).extracting(DoctorItemStatisticsResponse::doctorName)
                .containsExactly("High", "Low");
        assertThat(result.totalDoctors()).isEqualTo(4);
        assertThat(result.totalNurses()).isEqualTo(6);
    }

    @Test
    @DisplayName("Department patient total counts each patient once across visits and admissions")
    void departmentPatientsAreDistinctAcrossVisitsAndAdmissions() {
        Department department = new Department();
        department.setDepartmentId(5);
        UUID onlyVisited = UUID.randomUUID();
        UUID both = UUID.randomUUID();
        UUID onlyAdmitted = UUID.randomUUID();

        when(departmentServices.getDepartmentById(5)).thenReturn(department);
        when(doctorRepository.findTop5DoctorsByDepartment(5)).thenReturn(Collections.emptyList());
        when(medicalExaminationRepository.findDistinctPatientIdsByDepartment(5))
                .thenReturn(List.of(onlyVisited, both));
        when(hospitalAdmissionRepository.findDistinctPatientIdsByDepartment(5))
                .thenReturn(List.of(both, onlyAdmitted));

        TotalStatisticsByDepartmentResponse result = statisticsServices.getStatisticsByDepartment(5);

        assertThat(result.totalPatients()).isEqualTo(3);
        verify(patientRepository, org.mockito.Mockito.never()).count();
    }

    @Test
    @DisplayName("Department with no visits or admissions has zero patients")
    void departmentWithoutPatients() {
        Department department = new Department();
        department.setDepartmentId(9);

        when(departmentServices.getDepartmentById(9)).thenReturn(department);
        when(doctorRepository.findTop5DoctorsByDepartment(9)).thenReturn(Collections.emptyList());
        when(medicalExaminationRepository.findDistinctPatientIdsByDepartment(9)).thenReturn(List.of());
        when(hospitalAdmissionRepository.findDistinctPatientIdsByDepartment(9)).thenReturn(List.of());

        assertThat(statisticsServices.getStatisticsByDepartment(9).totalPatients()).isZero();
    }

    private Doctor doctor(String name, double rating) {
        Doctor doctor = new Doctor();
        doctor.setStaffId(UUID.randomUUID());
        doctor.setFullName(name);
        doctor.setRating(rating);
        return doctor;
    }
}
