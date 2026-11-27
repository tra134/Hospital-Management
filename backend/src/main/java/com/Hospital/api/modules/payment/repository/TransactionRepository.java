package com.Hospital.api.modules.payment.repository;

import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.payment.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    // Payment notifications lock the row, so duplicates and the expiry job are applied one at a time
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM Transaction t WHERE t.transactionId = :transactionId")
    Optional<Transaction> findByIdForUpdate(@Param("transactionId") UUID transactionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Transaction> findByStatusAndDeletedIsFalseAndExpiresAtBefore(TransactionStatus status, Instant time);

    Page<Transaction> findByPaymentMethodInAndStatusInAndPaymentTypeInOrderByCreatedAtDesc(
            List<String> paymentMethods,
            List<TransactionStatus> transactionStatus,
            List<PaymentType> paymentTypes,
            Pageable pageable
    );

    long countByPaymentMethod(String paymentMethod);

    List<Transaction> findByCreatedAtBetweenAndPaymentTypeInAndStatus(
            Instant startDate,
            Instant endDate,
            List<PaymentType> paymentTypes,
            TransactionStatus status
    );

    Page<Transaction> findByCreatedAtBetweenAndAccountAndStatusOrderByCreatedAtDesc(
            Instant startDate,
            Instant endDate,
            Account account,
            TransactionStatus status,
            Pageable pageable
    );

    List<Transaction> findByCreatedAtBetweenAndAccountAndStatusOrderByCreatedAtDesc(
            Instant startDate,
            Instant endDate,
            Account account,
            TransactionStatus status
    );

    @Query("SELECT SUM(t.amount) " +
            "FROM Transaction t " +
            "WHERE t.createdAt BETWEEN :startDate AND :endDate " +
            "AND t.account = :account AND t.status = :status")
    BigDecimal sumAmountByCreatedAtBetweenAndAccount(
            @Param("startDate") Instant startDate,
            @Param("endDate") Instant endDate,
            @Param("account") Account account,
            @Param("status") TransactionStatus status
    );

    List<Transaction> findByStatusAndHospitalAdmissionIsNotNullAndHospitalAdmission_Department_DepartmentIdAndCreatedAtBetweenOrderByCreatedAtAsc(
            TransactionStatus status,
            int departmentId,
            Instant startDate,
            Instant endDate
    );
}