package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.entity.marketplace.InventoryReservation;
import com.pomegranate.backend.entity.marketplace.ReservationStatus;
import com.pomegranate.backend.entity.marketplace.SellerInventory;
import com.pomegranate.backend.exception.BadRequestException;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.repository.marketplace.InventoryReservationRepository;
import com.pomegranate.backend.repository.marketplace.SellerInventoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class InventoryReservationServiceImpl implements InventoryReservationService {

    private static final Logger log = LoggerFactory.getLogger(InventoryReservationServiceImpl.class);

    private final InventoryReservationRepository reservationRepository;
    private final SellerInventoryRepository inventoryRepository;

    public InventoryReservationServiceImpl(
            InventoryReservationRepository reservationRepository,
            SellerInventoryRepository inventoryRepository) {
        this.reservationRepository = reservationRepository;
        this.inventoryRepository = inventoryRepository;
    }

    @Override
    @Transactional
    public int releaseExpiredReservations() {
        List<InventoryReservation> expired = reservationRepository.findExpiredActiveReservations(Instant.now());
        if (expired.isEmpty()) {
            return 0;
        }

        // Lock inventories first in ascending order (Tier 5)
        List<Long> inventoryIds = expired.stream()
                .map(r -> r.getSellerInventory().getId())
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        List<SellerInventory> lockedInventories = inventoryRepository.findAllByIdInOrderByIdAscForUpdate(inventoryIds);
        var inventoryMap = lockedInventories.stream()
                .collect(Collectors.toMap(SellerInventory::getId, inv -> inv));

        int releasedCount = 0;
        for (InventoryReservation res : expired) {
            SellerInventory inv = inventoryMap.get(res.getSellerInventory().getId());
            if (inv != null) {
                int newReserved = Math.max(0, inv.getReservedQuantity() - res.getReservedQuantity());
                inv.setReservedQuantity(newReserved);
                inventoryRepository.save(inv);
            }
            res.setStatus(ReservationStatus.RELEASED_EXPIRED);
            reservationRepository.save(res);
            releasedCount++;
        }

        log.info("Released {} expired inventory reservations", releasedCount);
        return releasedCount;
    }

    @Override
    @Transactional
    public void cancelReservation(Long reservationId, String cancelledByUsername) {
        InventoryReservation res = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found: " + reservationId));

        if (res.getStatus() != ReservationStatus.ACTIVE) {
            throw new BadRequestException("Only ACTIVE reservations can be cancelled");
        }

        // Lock inventory first (Tier 5)
        SellerInventory inv = inventoryRepository.findByIdForUpdate(res.getSellerInventory().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Inventory not found"));

        // Lock reservation (Tier 6)
        InventoryReservation lockedRes = reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));

        int newReserved = Math.max(0, inv.getReservedQuantity() - lockedRes.getReservedQuantity());
        inv.setReservedQuantity(newReserved);
        inventoryRepository.save(inv);

        lockedRes.setStatus(ReservationStatus.RELEASED_CANCELLED);
        reservationRepository.save(lockedRes);

        log.info("Reservation {} cancelled by user {}", reservationId, cancelledByUsername);
    }
}
