package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.PaymentAttempt;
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
public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT pa FROM PaymentAttempt pa WHERE pa.id = :id")
    Optional<PaymentAttempt> findByIdForUpdate(@Param("id") Long id);

    Optional<PaymentAttempt> findByIdempotencyKey(UUID idempotencyKey);

    Optional<PaymentAttempt> findByGatewayNameAndGatewayOrderId(String gatewayName, String gatewayOrderId);

    Optional<PaymentAttempt> findByGatewayNameAndGatewayPaymentId(String gatewayName, String gatewayPaymentId);

    List<PaymentAttempt> findByOrderId(Long orderId);

    Optional<PaymentAttempt> findTopByOrderIdOrderByCreatedAtDesc(Long orderId);

    List<PaymentAttempt> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);

    List<PaymentAttempt> findAllByOrderByCreatedAtDesc();
}
