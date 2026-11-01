package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.SellerLicense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SellerLicenseRepository extends JpaRepository<SellerLicense, Long> {

    List<SellerLicense> findByApplicationId(Long applicationId);

    List<SellerLicense> findBySellerId(Long sellerId);
}
