package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.QuotationRevision;
import com.pomegranate.backend.entity.marketplace.QuotationRevisionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuotationRevisionRepository extends JpaRepository<QuotationRevision, Long> {
    Optional<QuotationRevision> findByQuotationIdAndRevisionNumber(Long quotationId, int revisionNumber);
    List<QuotationRevision> findByQuotationIdOrderByRevisionNumberAsc(Long quotationId);
    List<QuotationRevision> findByQuotationIdOrderByRevisionNumberDesc(Long quotationId);

    @Query("SELECT COALESCE(MAX(qr.revisionNumber), 0) FROM QuotationRevision qr WHERE qr.quotation.id = :quotationId")
    int findMaxRevisionNumberByQuotationId(@Param("quotationId") Long quotationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT qr FROM QuotationRevision qr WHERE qr.quotation.id = :quotationId AND qr.revisionNumber = :revisionNumber")
    Optional<QuotationRevision> findByQuotationIdAndRevisionNumberForUpdate(
        @Param("quotationId") Long quotationId,
        @Param("revisionNumber") int revisionNumber
    );

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT qr FROM QuotationRevision qr WHERE qr.quotation.id = :quotationId AND qr.revisionNumber = :revisionNumber")
    Optional<QuotationRevision> findByQuotationIdAndRevisionNumberForShare(
        @Param("quotationId") Long quotationId,
        @Param("revisionNumber") int revisionNumber
    );
}
