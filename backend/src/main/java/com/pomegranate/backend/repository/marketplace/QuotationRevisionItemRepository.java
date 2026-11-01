package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.QuotationRevisionItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuotationRevisionItemRepository extends JpaRepository<QuotationRevisionItem, Long> {
    List<QuotationRevisionItem> findByQuotationIdAndRevisionNumberOrderBySellerInventoryIdAsc(Long quotationId, int revisionNumber);
    Optional<QuotationRevisionItem> findByQuotationIdAndRevisionNumberAndSellerInventoryId(Long quotationId, int revisionNumber, Long sellerInventoryId);
    void deleteByQuotationIdAndRevisionNumberAndId(Long quotationId, int revisionNumber, Long id);
}
