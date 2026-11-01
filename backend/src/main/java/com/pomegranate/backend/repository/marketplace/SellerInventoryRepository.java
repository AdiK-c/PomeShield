package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.SellerInventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface SellerInventoryRepository extends JpaRepository<SellerInventory, Long> {
    List<SellerInventory> findBySellerId(Long sellerId);
    Page<SellerInventory> findBySellerId(Long sellerId, Pageable pageable);
    Optional<SellerInventory> findBySellerIdAndProductId(Long sellerId, Long productId);
    Optional<SellerInventory> findByIdAndSellerId(Long id, Long sellerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT si FROM SellerInventory si WHERE si.id IN :ids ORDER BY si.id ASC")
    List<SellerInventory> findAllByIdInOrderByIdAscForUpdate(@Param("ids") Collection<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT si FROM SellerInventory si WHERE si.id = :id")
    Optional<SellerInventory> findByIdForUpdate(@Param("id") Long id);
}
