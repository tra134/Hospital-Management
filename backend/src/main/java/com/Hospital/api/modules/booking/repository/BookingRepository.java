package com.Hospital.api.modules.booking.repository;

import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Repository
public interface BookingRepository extends JpaRepository<Booking, UUID> {

    // Unpaid bookings of a time slot whose MoMo or VNPay payment can still complete
    @Query("SELECT COUNT(b) FROM Booking b " +
            "WHERE b.timeSlot.timeSlotId = :timeSlotId " +
            "AND b.deleted = true AND b.cancelled = false " +
            "AND b.transaction.status = :status AND b.transaction.expiresAt > :now")
    long countPendingReservations(
            @Param("timeSlotId") String timeSlotId,
            @Param("status") TransactionStatus status,
            @Param("now") Instant now
    );

    long countByTimeSlot_DoctorScheduleAndDeletedIsFalseAndQueueNumberGreaterThan(
            DoctorSchedule doctorSchedule,
            int queueNumber
    );

    Optional<Booking> findByRefundedTransactionId(UUID transactionId);

    List<Booking> findByRefundedTransactionIdIn(Collection<UUID> transactionIds);

    @Query("SELECT MAX(b.queueNumber) " +
            "FROM Booking b " +
            "WHERE b.timeSlot.doctorSchedule = :doctorSchedule " +
            "AND b.deleted = false"
    )
    Long maxQueueNumberByDoctorSchedule(@Param("doctorSchedule") DoctorSchedule doctorSchedule);

    Optional<Booking> findByBookingCodeAndDeletedIsFalse(String bookingCode);

    Page<Booking> findBookingsByTimeSlot_DoctorScheduleAndQueueNumberLessThanEqualAndDeletedIsFalseOrderByQueueNumberDesc(
            DoctorSchedule doctorSchedule,
            int queueNumber,
            Pageable pageable
    );

    @Query("SELECT b FROM Booking b " +
            "WHERE b.patientProfile.patientProfileId = :patientProfileId " +
            "AND b.timeSlot.doctorSchedule.doctorScheduleId = :doctorScheduleId " +
            "AND b.deleted = false "
    )
    Optional<Booking> nurseFindBooking(
            @Param("patientProfileId") UUID patientProfileId,
            @Param("doctorScheduleId") UUID doctorScheduleId
    );

    @Query("SELECT CAST(b.createdAt AS DATE), COUNT(b) " +
            "FROM Booking b " +
            "WHERE b.createdAt BETWEEN :startDate AND :endDate AND b.deleted = false " +
            "GROUP BY CAST(b.createdAt AS DATE) " +
            "ORDER BY CAST(b.createdAt AS DATE) ASC")
    List<Object[]> countBookingsByCreatedAtBetweenAndDeletedIsFalse(
            @Param("startDate") Instant startDate,
            @Param("endDate") Instant endDate);

    @Query("SELECT CAST(b.createdAt AS DATE), COUNT(b) " +
            "FROM Booking b " +
            "WHERE b.createdAt BETWEEN :startDate AND :endDate AND b.deleted = false " +
            "AND b.timeSlot.doctorSchedule.doctor.department.departmentId = :departmentId " +
            "GROUP BY CAST(b.createdAt AS DATE) " +
            "ORDER BY CAST(b.createdAt AS DATE) ASC")
    List<Object[]> countBookingsByCreatedAtBetweenAndDepartmentAndDeletedIsFalse(
            @Param("startDate") Instant startDate,
            @Param("endDate") Instant endDate,
            @Param("departmentId") int departmentId);

    @Query("SELECT d, COALESCE(COUNT(b), 0) " +
            "FROM Department d " +
            "LEFT JOIN Booking b ON b.timeSlot.doctorSchedule.doctor.department = d AND b.deleted = false " +
            "GROUP BY d " +
            "ORDER BY COALESCE(COUNT(b), 0) DESC"
    )
    List<Object[]> findTop5DepartmentsWithBookingsCount(Pageable pageable);

    Optional<Booking> findByPatientProfileAndTimeSlot_DoctorScheduleAndDeletedIsFalse(
            PatientProfile patientProfile,
            DoctorSchedule doctorSchedule
    );

    @Query("SELECT b FROM Booking b " +
            "JOIN b.timeSlot ds " +
            "WHERE ds.date < :date " +
            "AND b.cancelled = false " +
            "AND b.medicalExaminationRecord IS NULL "
    )
    List<Booking> findExpiredBookings(@Param("date") LocalDate date);

    @Query("SELECT b FROM Booking b WHERE b.cancelled = false AND b.deleted = false AND b.refundedTransactionId IS NULL"
            + " AND b.transaction.createdAt BETWEEN :startDate AND :endDate"
            + " AND b.transaction.status = :transactionStatus"
            + " AND b.timeSlot.doctorSchedule.doctor.department.departmentId = :departmentId")
    List<Booking> findSuccessfulBookingsWithinDateRangeAndByDepartment(
            @Param("startDate") Instant startDate,
            @Param("endDate") Instant endDate,
            @Param("transactionStatus") TransactionStatus transactionStatus,
            @Param("departmentId") int departmentId);

    // The response reads slot, schedule, doctor and department of each booking; fetch them in one query.
    @EntityGraph(attributePaths = {
            "timeSlot", "timeSlot.doctorSchedule", "timeSlot.doctorSchedule.doctor",
            "timeSlot.doctorSchedule.doctor.department", "medicalExaminationRecord"
    })
    Page<Booking> findByPatientProfileAndDeletedIsFalseOrderByTimeSlot_DateDesc(
            PatientProfile patientProfile,
            Pageable pageable
    );
}