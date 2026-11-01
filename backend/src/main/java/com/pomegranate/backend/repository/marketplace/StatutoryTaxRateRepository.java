package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.StatutoryTaxRate;
import com.pomegranate.backend.entity.marketplace.TaxApprovalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface StatutoryTaxRateRepository extends JpaRepository<StatutoryTaxRate, Long> {

    @Query("SELECT s FROM StatutoryTaxRate s WHERE s.hsnCode = :hsnCode " +
           "AND s.jurisdictionCode = :jurisdictionCode " +
           "AND s.approvalStatus = :status " +
           "AND :date BETWEEN s.validFrom AND s.validTo")
    Optional<StatutoryTaxRate> findActiveRate(
            @Param("hsnCode") String hsnCode,
            @Param("jurisdictionCode") String jurisdictionCode,
            @Param("status") TaxApprovalStatus status,
            @Param("date") LocalDate date);
}
