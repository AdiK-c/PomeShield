package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.ProductCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductCategoryRepository extends JpaRepository<ProductCategory, Long> {
    Optional<ProductCategory> findByCodeIgnoreCase(String code);
    Optional<ProductCategory> findByNameIgnoreCase(String name);
    List<ProductCategory> findByActiveTrueOrderByNameAsc();
}
