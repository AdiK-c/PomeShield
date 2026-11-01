package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.Quotation;
import com.pomegranate.backend.entity.marketplace.QuotationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuotationRepository extends JpaRepository<Quotation, Long> {
    Optional<Quotation> findByTreatmentRequestIdAndSellerId(Long treatmentRequestId, Long sellerId);
    List<Quotation> findByTreatmentRequestId(Long treatmentRequestId);
    List<Quotation> findBySellerId(Long sellerId);
    List<Quotation> findBySellerIdOrderByCreatedAtDesc(Long sellerId);

    @Query("SELECT q FROM Quotation q WHERE q.treatmentRequest.farmerUser.id = :farmerUserId ORDER BY q.createdAt DESC")
    List<Quotation> findByFarmerUserIdOrderByCreatedAtDesc(@Param("farmerUserId") Long farmerUserId);

    Optional<Quotation> findByTreatmentRequestIdAndStatus(Long treatmentRequestId, QuotationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT q FROM Quotation q WHERE q.id = :id")
    Optional<Quotation> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT q FROM Quotation q WHERE q.id = :id")
    Optional<Quotation> findByIdForShare(@Param("id") Long id);
}
