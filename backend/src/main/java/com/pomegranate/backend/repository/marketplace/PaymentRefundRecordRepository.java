package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.PaymentRefundRecord;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRefundRecordRepository extends JpaRepository<PaymentRefundRecord, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM PaymentRefundRecord r WHERE r.id = :id")
    Optional<PaymentRefundRecord> findByIdForUpdate(@Param("id") Long id);

    Optional<PaymentRefundRecord> findByRefundRequestId(UUID refundRequestId);

    List<PaymentRefundRecord> findByPaymentAttemptId(Long paymentAttemptId);

    @Query("SELECT COALESCE(SUM(r.amountInPaise), 0) FROM PaymentRefundRecord r WHERE r.paymentAttempt.id = :paymentAttemptId AND r.status IN ('INITIATED', 'SUBMITTED_TO_GATEWAY', 'SUCCEEDED')")
    long sumCommittedRefundAmountByPaymentAttemptId(@Param("paymentAttemptId") Long paymentAttemptId);
}
