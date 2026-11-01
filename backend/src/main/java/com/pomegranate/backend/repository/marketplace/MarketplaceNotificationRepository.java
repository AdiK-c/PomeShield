package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.MarketplaceNotification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MarketplaceNotificationRepository extends JpaRepository<MarketplaceNotification, Long> {

    List<MarketplaceNotification> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<MarketplaceNotification> findByUserIdAndIsReadFalseOrderByCreatedAtDesc(Long userId);

    long countByUserIdAndIsReadFalse(Long userId);

    Page<MarketplaceNotification> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<MarketplaceNotification> findByUserIdAndIsReadFalseOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<MarketplaceNotification> findByUserIdAndCategoryOrderByCreatedAtDesc(Long userId, String category, Pageable pageable);

    Page<MarketplaceNotification> findByUserIdAndCategoryAndIsReadFalseOrderByCreatedAtDesc(Long userId, String category, Pageable pageable);
}
