package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.Seller;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SellerRepository extends JpaRepository<Seller, Long> {

    Optional<Seller> findByUserId(Long userId);

    Optional<Seller> findByUserIdAndActiveTrue(Long userId);

    boolean existsByUserIdAndActiveTrue(Long userId);

    boolean existsByTradeLicenseNumber(String tradeLicenseNumber);

    List<Seller> findByDistrictIgnoreCaseAndActiveTrue(String district);

    List<Seller> findByDistrictIgnoreCaseAndTalukaIgnoreCaseAndActiveTrue(String district, String taluka);

    Page<Seller> findByActive(boolean active, Pageable pageable);
}
