package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.ConsentStatus;
import com.pomegranate.backend.entity.marketplace.FarmerConsent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FarmerConsentRepository extends JpaRepository<FarmerConsent, Long> {

    List<FarmerConsent> findByTreatmentRequestIdOrderByGrantedAtDesc(Long treatmentRequestId);

    Optional<FarmerConsent> findFirstByTreatmentRequestIdAndStatusOrderByGrantedAtDesc(Long treatmentRequestId, ConsentStatus status);

    List<FarmerConsent> findByFarmerUserIdOrderByGrantedAtDesc(Long farmerUserId);
}
