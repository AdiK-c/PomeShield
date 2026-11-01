package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.SellerCategoryAuthorization;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SellerCategoryAuthorizationRepository extends JpaRepository<SellerCategoryAuthorization, Long> {
    List<SellerCategoryAuthorization> findBySellerId(Long sellerId);
    List<SellerCategoryAuthorization> findBySellerIdAndActiveTrue(Long sellerId);
    List<SellerCategoryAuthorization> findByCategoryIdAndActiveTrue(Long categoryId);
    Optional<SellerCategoryAuthorization> findBySellerIdAndCategoryId(Long sellerId, Long categoryId);
    Optional<SellerCategoryAuthorization> findBySellerIdAndCategoryIdAndActiveTrue(Long sellerId, Long categoryId);
    boolean existsBySellerIdAndCategoryIdAndActiveTrue(Long sellerId, Long categoryId);
    boolean existsBySellerIdAndCategoryCodeIgnoreCaseAndActiveTrue(Long sellerId, String categoryCode);
}
