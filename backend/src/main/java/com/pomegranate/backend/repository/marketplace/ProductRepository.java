package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("SELECT DISTINCT p FROM Product p " +
           "LEFT JOIN p.category c " +
           "LEFT JOIN p.labelInstructions li " +
           "WHERE p.active = true " +
           "AND (:category IS NULL OR LOWER(c.code) = :category OR LOWER(c.name) = :category) " +
           "AND (:crop IS NULL OR LOWER(p.targetCrop) = :crop) " +
           "AND (:targetDisease IS NULL OR LOWER(li.targetDiseaseOrPest) LIKE :targetDisease) " +
           "AND (:search IS NULL OR LOWER(p.brandName) LIKE :search " +
           "     OR LOWER(p.genericChemicalName) LIKE :search " +
           "     OR LOWER(p.manufacturer) LIKE :search)")
    Page<Product> findProductsWithFilters(
            @Param("category") String category,
            @Param("crop") String crop,
            @Param("targetDisease") String targetDisease,
            @Param("search") String search,
            Pageable pageable);

    @Query("SELECT DISTINCT p FROM Product p " +
           "LEFT JOIN p.category c " +
           "LEFT JOIN p.labelInstructions li " +
           "WHERE (:active IS NULL OR p.active = :active) " +
           "AND (:category IS NULL OR LOWER(c.code) = :category OR LOWER(c.name) = :category) " +
           "AND (:crop IS NULL OR LOWER(p.targetCrop) = :crop) " +
           "AND (:targetDisease IS NULL OR LOWER(li.targetDiseaseOrPest) LIKE :targetDisease) " +
           "AND (:search IS NULL OR LOWER(p.brandName) LIKE :search " +
           "     OR LOWER(p.genericChemicalName) LIKE :search " +
           "     OR LOWER(p.manufacturer) LIKE :search)")
    Page<Product> findAllProductsAdminWithFilters(
            @Param("active") Boolean active,
            @Param("category") String category,
            @Param("crop") String crop,
            @Param("targetDisease") String targetDisease,
            @Param("search") String search,
            Pageable pageable);

    List<Product> findBySellerId(Long sellerId);
}
