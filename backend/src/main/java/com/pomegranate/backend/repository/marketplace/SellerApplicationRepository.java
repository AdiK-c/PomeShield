package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.ApplicationStatus;
import com.pomegranate.backend.entity.marketplace.SellerApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface SellerApplicationRepository extends JpaRepository<SellerApplication, Long> {

    Optional<SellerApplication> findTopByApplicantIdOrderByIdDesc(Long applicantId);

    List<SellerApplication> findByApplicantId(Long applicantId);

    boolean existsByApplicantIdAndApplicationStatusIn(Long applicantId, Collection<ApplicationStatus> statuses);

    boolean existsByTradeLicenseNumber(String tradeLicenseNumber);

    Page<SellerApplication> findByApplicationStatus(ApplicationStatus status, Pageable pageable);

    Page<SellerApplication> findByApplicationStatusAndDistrictIgnoreCase(ApplicationStatus status, String district, Pageable pageable);

    Page<SellerApplication> findByDistrictIgnoreCase(String district, Pageable pageable);
}
