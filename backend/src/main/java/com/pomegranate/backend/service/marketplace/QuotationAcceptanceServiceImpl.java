package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.QuotationDTO;
import com.pomegranate.backend.entity.User;
import com.pomegranate.backend.entity.marketplace.*;
import com.pomegranate.backend.exception.BadRequestException;
import com.pomegranate.backend.exception.ForbiddenException;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.repository.marketplace.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class QuotationAcceptanceServiceImpl implements QuotationAcceptanceService {

    private static final Logger log = LoggerFactory.getLogger(QuotationAcceptanceServiceImpl.class);
    private static final Duration DEFAULT_RESERVATION_DURATION = Duration.ofHours(48);

    private final QuotationRepository quotationRepository;
    private final QuotationRevisionRepository revisionRepository;
    private final QuotationRevisionItemRepository revisionItemRepository;
    private final SellerInventoryRepository inventoryRepository;
    private final InventoryReservationRepository reservationRepository;
    private final TreatmentRequestRepository treatmentRequestRepository;
    private final UserRepository userRepository;
    private final QuotationService quotationService;

    public QuotationAcceptanceServiceImpl(
            QuotationRepository quotationRepository,
            QuotationRevisionRepository revisionRepository,
            QuotationRevisionItemRepository revisionItemRepository,
            SellerInventoryRepository inventoryRepository,
            InventoryReservationRepository reservationRepository,
            TreatmentRequestRepository treatmentRequestRepository,
            UserRepository userRepository,
            QuotationService quotationService) {
        this.quotationRepository = quotationRepository;
        this.revisionRepository = revisionRepository;
        this.revisionItemRepository = revisionItemRepository;
        this.inventoryRepository = inventoryRepository;
        this.reservationRepository = reservationRepository;
        this.treatmentRequestRepository = treatmentRequestRepository;
        this.userRepository = userRepository;
        this.quotationService = quotationService;
    }

    private User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    @Override
    @Transactional
    public QuotationDTO acceptQuotationRevision(String farmerUsername, Long quotationId, int revisionNumber) {
        User farmer = getUserByUsername(farmerUsername);

        // Tier 1: Lock Quotation FOR UPDATE
        Quotation quotation = quotationRepository.findByIdForUpdate(quotationId)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation not found: " + quotationId));

        if (!quotation.getTreatmentRequest().getFarmerUser().getId().equals(farmer.getId())) {
            throw new ForbiddenException("Quotation does not belong to the authenticated farmer");
        }

        if (quotation.getStatus() == QuotationStatus.ACCEPTED) {
            throw new BadRequestException("Quotation is already accepted");
        }
        if (quotation.getStatus() != QuotationStatus.SUBMITTED) {
            throw new BadRequestException("Only submitted quotations can be accepted; current status: " + quotation.getStatus());
        }

        // Tier 2: Lock QuotationRevision FOR UPDATE
        QuotationRevision revision = revisionRepository.findByQuotationIdAndRevisionNumberForUpdate(quotationId, revisionNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation revision not found: " + revisionNumber));

        if (revision.getStatus() != QuotationRevisionStatus.SUBMITTED) {
            throw new BadRequestException("Revision is not in SUBMITTED state: " + revision.getStatus());
        }
        if (revision.getValidUntil().isBefore(Instant.now())) {
            revision.setStatus(QuotationRevisionStatus.EXPIRED);
            revisionRepository.save(revision);
            throw new BadRequestException("Quotation revision has expired at: " + revision.getValidUntil());
        }

        // Check seller active status
        if (!quotation.getSeller().isActive()) {
            throw new BadRequestException("Seller is currently not active");
        }

        // Fetch revision items
        List<QuotationRevisionItem> items = revisionItemRepository
                .findByQuotationIdAndRevisionNumberOrderBySellerInventoryIdAsc(quotationId, revisionNumber);
        if (items.isEmpty()) {
            throw new BadRequestException("Cannot accept revision with zero items");
        }

        // Tier 5: Lock SellerInventory in strict ASCENDING order of inventory ID to prevent deadlocks
        List<Long> inventoryIds = items.stream()
                .map(it -> it.getSellerInventory().getId())
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        List<SellerInventory> lockedInventories = inventoryRepository.findAllByIdInOrderByIdAscForUpdate(inventoryIds);
        Map<Long, SellerInventory> inventoryMap = lockedInventories.stream()
                .collect(Collectors.toMap(SellerInventory::getId, inv -> inv));

        // Aggregate required quantity per inventory ID
        Map<Long, Integer> requiredQuantities = new HashMap<>();
        for (QuotationRevisionItem it : items) {
            requiredQuantities.merge(it.getSellerInventory().getId(), it.getQuantity(), Integer::sum);
        }

        // Verify stock sufficiency
        for (Map.Entry<Long, Integer> entry : requiredQuantities.entrySet()) {
            SellerInventory inv = inventoryMap.get(entry.getKey());
            if (inv == null) {
                throw new BadRequestException("Inventory record missing: " + entry.getKey());
            }
            int available = inv.getStockQuantity() - inv.getReservedQuantity();
            if (available < entry.getValue()) {
                throw new BadRequestException("Insufficient stock for product " + inv.getProduct().getBrandName() +
                        ". Available: " + available + ", Requested: " + entry.getValue());
            }
        }

        // Tier 6: Reserve stock atomically and insert InventoryReservation rows
        Instant reservationExpiry = Instant.now().plus(DEFAULT_RESERVATION_DURATION);

        for (QuotationRevisionItem it : items) {
            SellerInventory inv = inventoryMap.get(it.getSellerInventory().getId());
            inv.setReservedQuantity(inv.getReservedQuantity() + it.getQuantity());
            inventoryRepository.save(inv);

            InventoryReservation reservation = new InventoryReservation();
            reservation.setQuotationId(quotationId);
            reservation.setRevisionNumber(revisionNumber);
            reservation.setSellerInventory(inv);
            reservation.setReservedQuantity(it.getQuantity());
            reservation.setStatus(ReservationStatus.ACTIVE);
            reservation.setExpiresAt(reservationExpiry);
            reservationRepository.save(reservation);
        }

        // Transition Quotation and Revision state
        quotation.setStatus(QuotationStatus.ACCEPTED);
        quotation.setAcceptedRevisionNumber(revisionNumber);
        quotationRepository.save(quotation);

        revision.setStatus(QuotationRevisionStatus.ACCEPTED);
        revisionRepository.save(revision);

        log.info("Quotation ID {} accepted at revision {} with {} items reserved until {}",
                quotation.getId(), revisionNumber, items.size(), reservationExpiry);

        return quotationService.getQuotationById(quotationId, farmerUsername);
    }
}
