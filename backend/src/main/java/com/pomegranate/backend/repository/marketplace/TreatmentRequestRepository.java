package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.TreatmentRequest;
import com.pomegranate.backend.entity.marketplace.TreatmentRequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TreatmentRequestRepository extends JpaRepository<TreatmentRequest, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT tr FROM TreatmentRequest tr WHERE tr.id = :id")
    Optional<TreatmentRequest> findByIdForUpdate(@Param("id") Long id);

    Page<TreatmentRequest> findByFarmerUserId(Long farmerUserId, Pageable pageable);

    Optional<TreatmentRequest> findByIdAndFarmerUserId(Long id, Long farmerUserId);

    Page<TreatmentRequest> findByStatus(TreatmentRequestStatus status, Pageable pageable);
}
