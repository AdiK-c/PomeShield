package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.PaymentReconciliationResolution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentReconciliationResolutionRepository extends JpaRepository<PaymentReconciliationResolution, Long> {

    List<PaymentReconciliationResolution> findByDiscrepancyId(Long discrepancyId);
}
