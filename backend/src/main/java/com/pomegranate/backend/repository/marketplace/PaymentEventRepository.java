package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.PaymentEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentEventRepository extends JpaRepository<PaymentEvent, Long> {

    Optional<PaymentEvent> findByGatewayNameAndEventId(String gatewayName, String eventId);

    Optional<PaymentEvent> findByGatewayNameAndGatewayPaymentId(String gatewayName, String gatewayPaymentId);
}
