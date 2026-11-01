package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.PaymentOutbox;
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
public interface PaymentOutboxRepository extends JpaRepository<PaymentOutbox, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT po FROM PaymentOutbox po WHERE po.id = :id")
    Optional<PaymentOutbox> findByIdForUpdate(@Param("id") Long id);

    Optional<PaymentOutbox> findByOutboxKey(String outboxKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT po FROM PaymentOutbox po WHERE " +
           "(po.status = 'PENDING' AND po.nextAttemptAt <= :now) OR " +
           "(po.status = 'FAILED_RETRYABLE' AND po.nextAttemptAt <= :now) OR " +
           "(po.status = 'PROCESSING' AND po.leaseExpiresAt <= :now) " +
           "ORDER BY po.id ASC")
    List<PaymentOutbox> findClaimableTasksForUpdate(@Param("now") Instant now, Pageable pageable);
}
