package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.PaymentReconciliationDiscrepancy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentReconciliationDiscrepancyRepository extends JpaRepository<PaymentReconciliationDiscrepancy, Long> {

    List<PaymentReconciliationDiscrepancy> findByPaymentAttemptId(Long paymentAttemptId);
}
