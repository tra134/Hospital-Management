package com.Hospital.api.modules.payment.repository;

import com.Hospital.api.modules.payment.entity.PaymentEvent;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentEventRepository extends JpaRepository<PaymentEvent, UUID> {

    // Locked, so two admins (or the job) cannot refund the same late payment twice
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM PaymentEvent e WHERE e.id = :id")
    Optional<PaymentEvent> findByIdForUpdate(@Param("id") UUID id);

    List<PaymentEvent> findByProviderAndOutcomeAndTransactionId(String provider, String outcome, UUID transactionId);

    List<PaymentEvent> findTop50ByProviderAndOutcomeOrderByCreatedAtAsc(String provider, String outcome);

    List<PaymentEvent> findByTransactionIdOrderByCreatedAtAsc(UUID transactionId);

    Page<PaymentEvent> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<PaymentEvent> findByOutcomeOrderByCreatedAtDesc(String outcome, Pageable pageable);
}
