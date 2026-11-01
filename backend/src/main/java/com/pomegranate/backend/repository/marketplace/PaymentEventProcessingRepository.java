package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.PaymentEventProcessing;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentEventProcessingRepository extends JpaRepository<PaymentEventProcessing, Long> {

    Optional<PaymentEventProcessing> findByPaymentEventId(Long paymentEventId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT pep FROM PaymentEventProcessing pep WHERE pep.id = :id")
    Optional<PaymentEventProcessing> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT pep FROM PaymentEventProcessing pep WHERE " +
           "(pep.status IN ('RECEIVED', 'READY', 'FAILED_RETRYABLE')) OR " +
           "(pep.status = 'PROCESSING' AND pep.leaseExpiresAt <= :now) " +
           "ORDER BY pep.id ASC")
    List<PaymentEventProcessing> findProcessableEventsForUpdate(@Param("now") Instant now, Pageable pageable);
}
