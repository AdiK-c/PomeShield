package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.PaymentReconciliationCorrection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentReconciliationCorrectionRepository extends JpaRepository<PaymentReconciliationCorrection, Long> {

    List<PaymentReconciliationCorrection> findByPriorResolutionId(Long priorResolutionId);
}
