package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.SellerMatchStatus;
import com.pomegranate.backend.entity.marketplace.TreatmentRequestSellerMatch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TreatmentRequestSellerMatchRepository extends JpaRepository<TreatmentRequestSellerMatch, Long> {

    List<TreatmentRequestSellerMatch> findByTreatmentRequestId(Long treatmentRequestId);

    Optional<TreatmentRequestSellerMatch> findByTreatmentRequestIdAndSellerId(Long treatmentRequestId, Long sellerId);

    Page<TreatmentRequestSellerMatch> findBySellerId(Long sellerId, Pageable pageable);

    Page<TreatmentRequestSellerMatch> findBySellerIdAndMatchStatus(Long sellerId, SellerMatchStatus matchStatus, Pageable pageable);

    boolean existsByTreatmentRequestIdAndSellerId(Long treatmentRequestId, Long sellerId);
}
