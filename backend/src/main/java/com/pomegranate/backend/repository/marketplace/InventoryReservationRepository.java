package com.pomegranate.backend.repository.marketplace;

import com.pomegranate.backend.entity.marketplace.InventoryReservation;
import com.pomegranate.backend.entity.marketplace.ReservationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryReservationRepository extends JpaRepository<InventoryReservation, Long> {
    List<InventoryReservation> findByQuotationIdAndRevisionNumberAndStatus(Long quotationId, int revisionNumber, ReservationStatus status);
    List<InventoryReservation> findByQuotationId(Long quotationId);
    List<InventoryReservation> findByQuotationIdAndStatus(Long quotationId, ReservationStatus status);
    List<InventoryReservation> findByOrderId(Long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ir FROM InventoryReservation ir WHERE ir.id = :id")
    Optional<InventoryReservation> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ir FROM InventoryReservation ir WHERE ir.id IN :ids ORDER BY ir.id ASC")
    List<InventoryReservation> findAllByIdInOrderByIdAscForUpdate(@Param("ids") Collection<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ir FROM InventoryReservation ir WHERE ir.quotationId = :quotationId AND ir.revisionNumber = :revisionNumber AND ir.status = :status ORDER BY ir.id ASC")
    List<InventoryReservation> findByQuotationIdAndRevisionNumberAndStatusForUpdate(
        @Param("quotationId") Long quotationId,
        @Param("revisionNumber") int revisionNumber,
        @Param("status") ReservationStatus status
    );

    @Query("SELECT ir FROM InventoryReservation ir WHERE ir.status = 'ACTIVE' AND ir.expiresAt <= :now")
    List<InventoryReservation> findExpiredActiveReservations(@Param("now") Instant now);
}
