package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.OrderSettlementDispute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderSettlementDisputeRepository extends JpaRepository<OrderSettlementDispute, Long> {

    List<OrderSettlementDispute> findByReceiptId(Long receiptId);

    List<OrderSettlementDispute> findByDisputeStatus(String disputeStatus);
}
