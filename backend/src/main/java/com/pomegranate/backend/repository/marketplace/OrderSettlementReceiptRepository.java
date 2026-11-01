package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.OrderSettlementReceipt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderSettlementReceiptRepository extends JpaRepository<OrderSettlementReceipt, Long> {

    Optional<OrderSettlementReceipt> findBySettlementTypeAndSettlementReference(String settlementType, String settlementReference);

    List<OrderSettlementReceipt> findByOrderId(Long orderId);

    List<OrderSettlementReceipt> findBySellerId(Long sellerId);
}
