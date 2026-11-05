package com.Hospital.api.modules.payment.repository;

import com.Hospital.api.modules.payment.constant.PaymentMethod;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.payment.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    Page<Transaction> findByPaymentMethodInAndStatusInAndPaymentTypeInOrderByCreatedAtDesc(
            List<PaymentMethod> paymentMethods,
            List<TransactionStatus> transactionStatus,
            List<PaymentType> paymentTypes,
            Pageable pageable
    );

    List<Transaction> findByPaymentMethodInAndStatusInAndPaymentTypeIn(
            List<PaymentMethod> paymentMethods,
            List<TransactionStatus> transactionStatus,
            List<PaymentType> paymentTypes
    );

    @Query("SELECT t FROM Transaction t " +
            "WHERE t.status IN :transactionStatus " +
            "AND (t.paymentMethod IN :paymentMethods OR t.paymentMethod IS NULL) " +
            "ORDER BY t.createdAt DESC")
    Page<Transaction> findFilteredTransactionsHasCashMethod(
            @Param("paymentMethods") List<PaymentMethod> paymentMethods,
            @Param("transactionStatus") List<TransactionStatus> transactionStatus,
            Pageable pageable);

    long countByPaymentMethod(PaymentMethod paymentMethod);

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
    Double sumAmountByCreatedAtBetweenAndAccount(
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