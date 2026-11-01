package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.Order;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);

    Optional<Order> findByOrderNumber(String orderNumber);

    List<Order> findByFarmerUserIdOrderByCreatedAtDesc(Long farmerUserId);

    List<Order> findBySellerIdOrderByCreatedAtDesc(Long sellerId);

    Optional<Order> findByQuotationId(Long quotationId);
}
