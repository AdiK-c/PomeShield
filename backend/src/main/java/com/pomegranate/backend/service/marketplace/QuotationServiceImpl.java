package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.*;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class QuotationServiceImpl implements QuotationService {

    private static final Logger log = LoggerFactory.getLogger(QuotationServiceImpl.class);

    private final QuotationRepository quotationRepository;
    private final QuotationRevisionRepository revisionRepository;
    private final QuotationRevisionItemRepository revisionItemRepository;
    private final SellerRepository sellerRepository;
    private final SellerInventoryRepository inventoryRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final StatutoryTaxRateRepository statutoryTaxRateRepository;
    private final TreatmentRequestRepository treatmentRequestRepository;
    private final NotificationService notificationService;

    public QuotationServiceImpl(
            QuotationRepository quotationRepository,
            QuotationRevisionRepository revisionRepository,
            QuotationRevisionItemRepository revisionItemRepository,
            SellerRepository sellerRepository,
            SellerInventoryRepository inventoryRepository,
            ProductRepository productRepository,
            UserRepository userRepository,
            StatutoryTaxRateRepository statutoryTaxRateRepository,
            TreatmentRequestRepository treatmentRequestRepository,
            NotificationService notificationService) {
        this.quotationRepository = quotationRepository;
        this.revisionRepository = revisionRepository;
        this.revisionItemRepository = revisionItemRepository;
        this.sellerRepository = sellerRepository;
        this.inventoryRepository = inventoryRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.statutoryTaxRateRepository = statutoryTaxRateRepository;
        this.treatmentRequestRepository = treatmentRequestRepository;
        this.notificationService = notificationService;
    }

    private User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    private Seller getActiveSellerByUsername(String username) {
        User user = getUserByUsername(username);
        return sellerRepository.findByUserId(user.getId())
                .filter(Seller::isActive)
                .orElseThrow(() -> new ForbiddenException("Active seller profile required"));
    }

    private String formatQuotationNumber(Long id) {
        return "QT-" + String.format("%06d", id);
    }

    @Override
    @Transactional
    public QuotationDTO createDraftQuotation(String sellerUsername, CreateQuotationDraftRequest request) {
        Seller seller = getActiveSellerByUsername(sellerUsername);

        if (request.getTreatmentRequestId() == null) {
            throw new BadRequestException("treatmentRequestId is required to create a quotation");
        }

        TreatmentRequest treatmentRequest = treatmentRequestRepository.findById(request.getTreatmentRequestId())
                .orElseThrow(() -> new ResourceNotFoundException("Treatment request not found: " + request.getTreatmentRequestId()));

        if (request.getFarmerUserId() != null && !treatmentRequest.getFarmerUser().getId().equals(request.getFarmerUserId())) {
            throw new BadRequestException("Treatment request farmer does not match farmerUserId");
        }

        Quotation quotation = new Quotation();
        quotation.setTreatmentRequest(treatmentRequest);
        quotation.setSeller(seller);
        quotation.setStatus(QuotationStatus.DRAFT);
        quotation = quotationRepository.save(quotation);

        SupplyTaxType supplyTaxType = determineSupplyTaxType(seller, treatmentRequest);

        QuotationRevision revision = new QuotationRevision();
        revision.setQuotation(quotation);
        revision.setRevisionNumber(1);
        revision.setStatus(QuotationRevisionStatus.DRAFT);
        revision.setNotes(request.getNotes());
        revision.setValidUntil(request.getValidUntil() != null ? request.getValidUntil() : Instant.now().plusSeconds(7 * 86400));
        revision = revisionRepository.save(revision);

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal taxTotal = BigDecimal.ZERO;

        List<QuotationRevisionItem> items = new ArrayList<>();
        for (AddLineItemRequest itemReq : request.getItems()) {
            SellerInventory inventory = inventoryRepository.findById(itemReq.getSellerInventoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Inventory not found: " + itemReq.getSellerInventoryId()));

            if (!inventory.getSeller().getId().equals(seller.getId())) {
                throw new BadRequestException("Inventory does not belong to seller");
            }
            if (!inventory.getProduct().getId().equals(itemReq.getProductId())) {
                throw new BadRequestException("Inventory product mismatch");
            }
            if (inventory.getStockQuantity() < itemReq.getQuantity()) {
                throw new BadRequestException("Requested quantity exceeds current stock for product: " + inventory.getProduct().getBrandName());
            }

            BigDecimal lineGross = itemReq.getUnitPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            TaxBreakdown taxBreakdown = calculateStatutoryTax(itemReq.getHSNCode(), lineGross, supplyTaxType, "DEFAULT");

            subtotal = subtotal.add(lineGross);
            taxTotal = taxTotal.add(taxBreakdown.getTaxAmount());

            QuotationRevisionItem revItem = new QuotationRevisionItem();
            revItem.setQuotationId(quotation.getId());
            revItem.setRevisionNumber(1);
            revItem.setSellerInventory(inventory);
            revItem.setProduct(inventory.getProduct());
            revItem.setQuantity(itemReq.getQuantity());
            revItem.setUnitPrice(itemReq.getUnitPrice());
            revItem.setHsnCode(itemReq.getHSNCode());
            revItem.setTaxJurisdiction(taxBreakdown.getTaxJurisdiction());
            revItem.setCgstRate(taxBreakdown.getCgstRate());
            revItem.setSgstRate(taxBreakdown.getSgstRate());
            revItem.setUtgstRate(taxBreakdown.getUtgstRate());
            revItem.setIgstRate(taxBreakdown.getIgstRate());
            revItem.setTaxAmount(taxBreakdown.getTaxAmount());
            revItem.setLineTotal(taxBreakdown.getLineTotal());

            items.add(revisionItemRepository.save(revItem));
        }

        revision.setSubtotal(subtotal);
        revision.setTaxTotal(taxTotal);
        revision.setTotalAmount(subtotal.add(taxTotal));
        revisionRepository.save(revision);

        return mapToDTO(quotation, Collections.singletonList(revision), Collections.singletonMap(revision.getId(), items));
    }

    @Override
    @Transactional
    public QuotationDTO appendRevision(String sellerUsername, Long quotationId, AppendRevisionRequest request) {
        Seller seller = getActiveSellerByUsername(sellerUsername);
        Quotation quotation = quotationRepository.findByIdForUpdate(quotationId)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation not found: " + quotationId));

        if (!quotation.getSeller().getId().equals(seller.getId())) {
            throw new ForbiddenException("Quotation does not belong to seller");
        }
        if (quotation.getStatus() == QuotationStatus.ACCEPTED) {
            throw new BadRequestException("Cannot revise an accepted quotation");
        }
        if (quotation.getStatus() == QuotationStatus.WITHDRAWN || quotation.getStatus() == QuotationStatus.EXPIRED) {
            throw new BadRequestException("Cannot revise a closed quotation");
        }

        SupplyTaxType supplyTaxType = determineSupplyTaxType(seller, quotation.getTreatmentRequest());

        int maxRev = revisionRepository.findMaxRevisionNumberByQuotationId(quotationId);
        int nextRevNumber = maxRev + 1;

        QuotationRevision revision = new QuotationRevision();
        revision.setQuotation(quotation);
        revision.setRevisionNumber(nextRevNumber);
        revision.setStatus(QuotationRevisionStatus.DRAFT);
        revision.setNotes(request.getNotes());
        revision.setValidUntil(request.getValidUntil() != null ? request.getValidUntil() : Instant.now().plusSeconds(7 * 86400));
        revision = revisionRepository.save(revision);

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal taxTotal = BigDecimal.ZERO;

        List<QuotationRevisionItem> items = new ArrayList<>();
        for (AddLineItemRequest itemReq : request.getItems()) {
            SellerInventory inventory = inventoryRepository.findById(itemReq.getSellerInventoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Inventory not found: " + itemReq.getSellerInventoryId()));

            if (!inventory.getSeller().getId().equals(seller.getId())) {
                throw new BadRequestException("Inventory does not belong to seller");
            }
            if (!inventory.getProduct().getId().equals(itemReq.getProductId())) {
                throw new BadRequestException("Inventory product mismatch");
            }

            BigDecimal lineGross = itemReq.getUnitPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            TaxBreakdown taxBreakdown = calculateStatutoryTax(itemReq.getHSNCode(), lineGross, supplyTaxType, "DEFAULT");

            subtotal = subtotal.add(lineGross);
            taxTotal = taxTotal.add(taxBreakdown.getTaxAmount());

            QuotationRevisionItem revItem = new QuotationRevisionItem();
            revItem.setQuotationId(quotation.getId());
            revItem.setRevisionNumber(nextRevNumber);
            revItem.setSellerInventory(inventory);
            revItem.setProduct(inventory.getProduct());
            revItem.setQuantity(itemReq.getQuantity());
            revItem.setUnitPrice(itemReq.getUnitPrice());
            revItem.setHsnCode(itemReq.getHSNCode());
            revItem.setTaxJurisdiction(taxBreakdown.getTaxJurisdiction());
            revItem.setCgstRate(taxBreakdown.getCgstRate());
            revItem.setSgstRate(taxBreakdown.getSgstRate());
            revItem.setUtgstRate(taxBreakdown.getUtgstRate());
            revItem.setIgstRate(taxBreakdown.getIgstRate());
            revItem.setTaxAmount(taxBreakdown.getTaxAmount());
            revItem.setLineTotal(taxBreakdown.getLineTotal());

            items.add(revisionItemRepository.save(revItem));
        }

        revision.setSubtotal(subtotal);
        revision.setTaxTotal(taxTotal);
        revision.setTotalAmount(subtotal.add(taxTotal));
        revisionRepository.save(revision);

        notificationService.sendNotification(
                quotation.getTreatmentRequest().getFarmerUser(),
                "QUOTATION_REVISED",
                "Quotation Revised",
                "Seller " + quotation.getSeller().getBusinessName() + " created Revision #" + revision.getRevisionNumber() + " for quotation QUO-" + quotation.getId(),
                "QUOTATION",
                quotation.getId()
        );

        return getQuotationById(quotationId, sellerUsername);
    }

    @Override
    @Transactional
    public QuotationDTO submitQuotation(String sellerUsername, Long quotationId) {
        Seller seller = getActiveSellerByUsername(sellerUsername);
        Quotation quotation = quotationRepository.findByIdForUpdate(quotationId)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation not found: " + quotationId));

        if (!quotation.getSeller().getId().equals(seller.getId())) {
            throw new ForbiddenException("Quotation does not belong to seller");
        }
        if (quotation.getStatus() == QuotationStatus.ACCEPTED) {
            throw new BadRequestException("Quotation is already accepted");
        }

        List<QuotationRevision> revisions = revisionRepository.findByQuotationIdOrderByRevisionNumberAsc(quotationId);
        if (revisions.isEmpty()) {
            throw new BadRequestException("Quotation has no revisions");
        }

        QuotationRevision latest = revisions.get(revisions.size() - 1);

        // Enforce statutory tax verification prior to submission: reject if tax configuration is unavailable/unverified
        SupplyTaxType supplyTaxType = determineSupplyTaxType(quotation.getSeller(), quotation.getTreatmentRequest());
        List<QuotationRevisionItem> latestItems = revisionItemRepository.findByQuotationIdAndRevisionNumberOrderBySellerInventoryIdAsc(
                quotationId, latest.getRevisionNumber());
        for (QuotationRevisionItem it : latestItems) {
            calculateStatutoryTax(it.getHsnCode(), it.getUnitPrice().multiply(BigDecimal.valueOf(it.getQuantity())), supplyTaxType, "DEFAULT");
        }

        for (QuotationRevision rev : revisions) {
            if (rev.getId().equals(latest.getId())) {
                rev.setStatus(QuotationRevisionStatus.SUBMITTED);
                rev.setSubmittedAt(Instant.now());
            } else if (rev.getStatus() == QuotationRevisionStatus.SUBMITTED) {
                rev.setStatus(QuotationRevisionStatus.SUPERSEDED);
            }
            revisionRepository.save(rev);
        }

        quotation.setStatus(QuotationStatus.SUBMITTED);
        quotationRepository.save(quotation);

        notificationService.sendNotification(
                quotation.getTreatmentRequest().getFarmerUser(),
                "QUOTATION_RECEIVED",
                "New Quotation Received",
                "Seller " + quotation.getSeller().getBusinessName() + " submitted quotation QUO-" + quotation.getId() + " for request #" + quotation.getTreatmentRequest().getId(),
                "QUOTATION",
                quotation.getId()
        );

        return getQuotationById(quotationId, sellerUsername);
    }

    @Override
    @Transactional
    public QuotationDTO withdrawQuotation(String sellerUsername, Long quotationId) {
        Seller seller = getActiveSellerByUsername(sellerUsername);
        Quotation quotation = quotationRepository.findByIdForUpdate(quotationId)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation not found: " + quotationId));

        if (!quotation.getSeller().getId().equals(seller.getId())) {
            throw new ForbiddenException("Quotation does not belong to seller");
        }
        if (quotation.getStatus() == QuotationStatus.ACCEPTED) {
            throw new BadRequestException("Cannot withdraw an accepted quotation");
        }

        quotation.setStatus(QuotationStatus.WITHDRAWN);
        quotationRepository.save(quotation);

        notificationService.sendNotification(
                quotation.getTreatmentRequest().getFarmerUser(),
                "QUOTATION_REJECTED",
                "Quotation Withdrawn",
                "Seller " + quotation.getSeller().getBusinessName() + " withdrew quotation QUO-" + quotation.getId(),
                "QUOTATION",
                quotation.getId()
        );

        List<QuotationRevision> revisions = revisionRepository.findByQuotationIdOrderByRevisionNumberAsc(quotationId);
        for (QuotationRevision rev : revisions) {
            if (rev.getStatus() == QuotationRevisionStatus.SUBMITTED || rev.getStatus() == QuotationRevisionStatus.DRAFT) {
                rev.setStatus(QuotationRevisionStatus.WITHDRAWN);
                revisionRepository.save(rev);
            }
        }

        return getQuotationById(quotationId, sellerUsername);
    }

    @Override
    @Transactional(readOnly = true)
    public QuotationDTO getQuotationById(Long id, String username) {
        User user = getUserByUsername(username);
        Quotation quotation = quotationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation not found: " + id));

        boolean isFarmer = quotation.getTreatmentRequest().getFarmerUser().getId().equals(user.getId());
        boolean isSeller = quotation.getSeller().getUser().getId().equals(user.getId());
        if (!isFarmer && !isSeller) {
            throw new ForbiddenException("Not authorized to view this quotation");
        }

        List<QuotationRevision> revisions = revisionRepository.findByQuotationIdOrderByRevisionNumberAsc(id);
        Map<Long, List<QuotationRevisionItem>> itemsByRevisionId = new HashMap<>();
        for (QuotationRevision rev : revisions) {
            itemsByRevisionId.put(rev.getId(), revisionItemRepository.findByQuotationIdAndRevisionNumberOrderBySellerInventoryIdAsc(id, rev.getRevisionNumber()));
        }

        return mapToDTO(quotation, revisions, itemsByRevisionId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuotationDTO> getQuotationsForFarmer(String farmerUsername) {
        User farmer = getUserByUsername(farmerUsername);
        List<Quotation> quotations = quotationRepository.findByFarmerUserIdOrderByCreatedAtDesc(farmer.getId());
        return quotations.stream().map(q -> {
            List<QuotationRevision> revs = revisionRepository.findByQuotationIdOrderByRevisionNumberAsc(q.getId());
            Map<Long, List<QuotationRevisionItem>> items = new HashMap<>();
            for (QuotationRevision r : revs) {
                items.put(r.getId(), revisionItemRepository.findByQuotationIdAndRevisionNumberOrderBySellerInventoryIdAsc(q.getId(), r.getRevisionNumber()));
            }
            return mapToDTO(q, revs, items);
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuotationDTO> getQuotationsForSeller(String sellerUsername) {
        Seller seller = getActiveSellerByUsername(sellerUsername);
        List<Quotation> quotations = quotationRepository.findBySellerIdOrderByCreatedAtDesc(seller.getId());
        return quotations.stream().map(q -> {
            List<QuotationRevision> revs = revisionRepository.findByQuotationIdOrderByRevisionNumberAsc(q.getId());
            Map<Long, List<QuotationRevisionItem>> items = new HashMap<>();
            for (QuotationRevision r : revs) {
                items.put(r.getId(), revisionItemRepository.findByQuotationIdAndRevisionNumberOrderBySellerInventoryIdAsc(q.getId(), r.getRevisionNumber()));
            }
            return mapToDTO(q, revs, items);
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuotationDTO> getQuotationsForTreatmentRequest(Long treatmentRequestId, String username) {
        User user = getUserByUsername(username);
        List<Quotation> quotations = quotationRepository.findByTreatmentRequestId(treatmentRequestId);
        return quotations.stream()
                .filter(q -> q.getTreatmentRequest().getFarmerUser().getId().equals(user.getId()) || q.getSeller().getUser().getId().equals(user.getId()))
                .map(q -> {
                    List<QuotationRevision> revs = revisionRepository.findByQuotationIdOrderByRevisionNumberAsc(q.getId());
                    Map<Long, List<QuotationRevisionItem>> items = new HashMap<>();
                    for (QuotationRevision r : revs) {
                        items.put(r.getId(), revisionItemRepository.findByQuotationIdAndRevisionNumberOrderBySellerInventoryIdAsc(q.getId(), r.getRevisionNumber()));
                    }
                    return mapToDTO(q, revs, items);
                }).collect(Collectors.toList());
    }

    public enum SupplyTaxType {
        INTER_STATE,
        INTRA_STATE,
        INTRA_UT
    }

    public static class TaxBreakdown {
        private final BigDecimal cgstRate;
        private final BigDecimal sgstRate;
        private final BigDecimal utgstRate;
        private final BigDecimal igstRate;
        private final BigDecimal taxAmount;
        private final BigDecimal lineTotal;
        private final String taxJurisdiction;
        private final String taxComponentLabel;

        public TaxBreakdown(BigDecimal cgstRate, BigDecimal sgstRate, BigDecimal utgstRate, BigDecimal igstRate,
                            BigDecimal taxAmount, BigDecimal lineTotal, String taxJurisdiction, String taxComponentLabel) {
            this.cgstRate = cgstRate;
            this.sgstRate = sgstRate;
            this.utgstRate = utgstRate;
            this.igstRate = igstRate;
            this.taxAmount = taxAmount;
            this.lineTotal = lineTotal;
            this.taxJurisdiction = taxJurisdiction;
            this.taxComponentLabel = taxComponentLabel;
        }

        public BigDecimal getCgstRate() { return cgstRate; }
        public BigDecimal getSgstRate() { return sgstRate; }
        public BigDecimal getUtgstRate() { return utgstRate; }
        public BigDecimal getIgstRate() { return igstRate; }
        public BigDecimal getTaxAmount() { return taxAmount; }
        public BigDecimal getLineTotal() { return lineTotal; }
        public String getTaxJurisdiction() { return taxJurisdiction; }
        public String getTaxComponentLabel() { return taxComponentLabel; }
    }

    private SupplyTaxType determineSupplyTaxType(Seller seller, TreatmentRequest treatmentRequest) {
        if (seller == null || treatmentRequest == null) {
            throw new BadRequestException("Seller and TreatmentRequest must both be present to determine GST supply jurisdiction.");
        }

        String sellerStateCode = seller.getGstStateCode();
        if (sellerStateCode == null || !PostalJurisdictionValidator.isRecognizedGstStateCode(sellerStateCode)) {
            throw new BadRequestException("Invalid or unverified seller GST state: Cannot calculate taxes or submit quotation without a valid 2-digit GST registration state code.");
        }

        String deliveryStateCode = treatmentRequest.getDeliveryStateCode();
        if (deliveryStateCode == null || deliveryStateCode.isBlank()) {
            throw new BadRequestException("Missing delivery state: Cannot determine tax jurisdiction for treatment request without verified delivery state code.");
        }

        String normalizedDeliveryState = PostalJurisdictionValidator.normalizeDeliveryStateCode(
                deliveryStateCode, treatmentRequest.getDeliveryPincode());
        if (!PostalJurisdictionValidator.isRecognizedGstStateCode(normalizedDeliveryState)) {
            throw new BadRequestException("Unknown GST state code: '" + deliveryStateCode + "'. Must be a recognized 2-digit GST state code.");
        }

        // Cross-check delivery state against the delivery pincode
        String pincode = treatmentRequest.getDeliveryPincode();
        if (pincode != null) {
            if (!PostalJurisdictionValidator.isPincodeCompatibleWithState(pincode, normalizedDeliveryState)) {
                String currentName = PostalJurisdictionValidator.RECOGNIZED_GST_STATE_CODES.get(normalizedDeliveryState);
                throw new BadRequestException("Delivery state and pincode mismatch: Treatment request pincode '" + pincode +
                        "' is not compatible with delivery state '" + normalizedDeliveryState + "' (" + (currentName != null ? currentName : "unknown") + ").");
            }
        }

        // Effective tax jurisdiction comparison:
        // Seller GSTIN identity is strictly preserved in sellerStateCode (e.g. 25, 28, 36, 37).
        // If seller is registered under merged UT 25 (legacy Daman and Diu), its effective tax jurisdiction within UT 26 is intra-UT.
        String effectiveSellerJurisdiction = "25".equals(sellerStateCode) ? "26" : sellerStateCode;
        if (!effectiveSellerJurisdiction.equals(normalizedDeliveryState)) {
            return SupplyTaxType.INTER_STATE;
        }

        // Intra-jurisdiction supplies: Distinguish Union Territories without legislature (levying UTGST under Act No. 14 of 2017)
        if (PostalJurisdictionValidator.isUnionTerritoryWithoutLegislature(normalizedDeliveryState)) {
            return SupplyTaxType.INTRA_UT;
        }

        return SupplyTaxType.INTRA_STATE;
    }

    private TaxBreakdown calculateStatutoryTax(
            String hsnCode,
            BigDecimal lineGross,
            SupplyTaxType supplyTaxType,
            String jurisdictionCode) {
        if (hsnCode == null || hsnCode.isBlank()) {
            throw new BadRequestException("HSN code is mandatory to compute and verify statutory tax rates");
        }
        String jurisdiction = (jurisdictionCode != null && !jurisdictionCode.isBlank()) ? jurisdictionCode : "DEFAULT";

        Optional<StatutoryTaxRate> rateOpt = statutoryTaxRateRepository.findActiveRate(
                hsnCode, jurisdiction, TaxApprovalStatus.ACTIVE, LocalDate.now());

        if (rateOpt.isEmpty() && !"DEFAULT".equalsIgnoreCase(jurisdiction)) {
            rateOpt = statutoryTaxRateRepository.findActiveRate(
                    hsnCode, "DEFAULT", TaxApprovalStatus.ACTIVE, LocalDate.now());
        }

        if (rateOpt.isEmpty()) {
            log.warn("Tax configuration rejected: No ACTIVE statutory tax rate found for HSN '{}' in jurisdiction '{}'.",
                    hsnCode, jurisdiction);
            throw new BadRequestException(
                    "Tax configuration unavailable: No approved statutory tax rate found for HSN code '" + hsnCode +
                    "' in jurisdiction '" + jurisdiction + "'. Quotations cannot be calculated or submitted with unverified taxes. " +
                    "An authorized statutory tax rate with ACTIVE status must be registered and approved before quotation creation."
            );
        }

        StatutoryTaxRate rate = rateOpt.get();
        BigDecimal cgst;
        BigDecimal sgst;
        BigDecimal utgst;
        BigDecimal igst;
        BigDecimal applicableRate;
        String taxComponentLabel;

        if (supplyTaxType == SupplyTaxType.INTER_STATE) {
            // Inter-state transaction: IGST only; CGST, SGST & UTGST must be strictly zero
            cgst = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            sgst = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            utgst = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            igst = rate.getIgstRate().setScale(2, RoundingMode.HALF_UP);
            applicableRate = igst;
            taxComponentLabel = igst.compareTo(BigDecimal.ZERO) == 0 ? "EXEMPT_0%" : "IGST";
            log.info("Inter-state supply: Applied approved IGST {}% for HSN '{}' (CGST=0%, SGST=0%, UTGST=0%) [Source: {}]",
                    igst, hsnCode, rate.getValidationSource());
        } else if (supplyTaxType == SupplyTaxType.INTRA_UT) {
            // Intra-UT transaction: CGST + UTGST under UTGST Act, 2017; SGST & IGST must be strictly zero
            cgst = rate.getCgstRate().setScale(2, RoundingMode.HALF_UP);
            sgst = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            utgst = rate.getSgstRate().setScale(2, RoundingMode.HALF_UP);
            igst = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            applicableRate = cgst.add(utgst);
            taxComponentLabel = applicableRate.compareTo(BigDecimal.ZERO) == 0 ? "EXEMPT_0%" : "CGST + UTGST";
            log.info("Intra-UT supply: Applied approved CGST {}% + UTGST {}% (Total {}%) for HSN '{}' (SGST=0%, IGST=0%) [Source: {}]",
                    cgst, utgst, applicableRate, hsnCode, rate.getValidationSource());
        } else {
            // Intra-state transaction: CGST + SGST under SGST Act, 2017; UTGST & IGST must be strictly zero
            cgst = rate.getCgstRate().setScale(2, RoundingMode.HALF_UP);
            sgst = rate.getSgstRate().setScale(2, RoundingMode.HALF_UP);
            utgst = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            igst = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            applicableRate = cgst.add(sgst);
            taxComponentLabel = applicableRate.compareTo(BigDecimal.ZERO) == 0 ? "EXEMPT_0%" : "CGST + SGST";
            log.info("Intra-state supply: Applied approved CGST {}% + SGST {}% (Total {}%) for HSN '{}' (UTGST=0%, IGST=0%) [Source: {}]",
                    cgst, sgst, applicableRate, hsnCode, rate.getValidationSource());
        }

        BigDecimal taxAmount = lineGross.multiply(applicableRate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal lineTotal = lineGross.add(taxAmount);

        return new TaxBreakdown(cgst, sgst, utgst, igst, taxAmount, lineTotal, rate.getJurisdictionCode(), taxComponentLabel);
    }

    private QuotationDTO mapToDTO(Quotation quotation, List<QuotationRevision> revisions, Map<Long, List<QuotationRevisionItem>> itemsByRevisionId) {
        QuotationDTO dto = new QuotationDTO();
        dto.setId(quotation.getId());
        dto.setQuotationNumber(formatQuotationNumber(quotation.getId()));
        dto.setTreatmentRequestId(quotation.getTreatmentRequest() != null ? quotation.getTreatmentRequest().getId() : null);
        dto.setSellerId(quotation.getSeller().getId());
        dto.setSellerStoreName(quotation.getSeller().getBusinessName());
        dto.setFarmerUserId(quotation.getTreatmentRequest().getFarmerUser().getId());
        dto.setStatus(quotation.getStatus());
        dto.setAcceptedRevisionNumber(quotation.getAcceptedRevisionNumber());
        dto.setCreatedAt(quotation.getCreatedAt());
        dto.setUpdatedAt(quotation.getUpdatedAt());

        List<QuotationRevisionDTO> revDtos = revisions.stream().map(rev -> {
            QuotationRevisionDTO rDto = new QuotationRevisionDTO();
            rDto.setRevisionNumber(rev.getRevisionNumber());
            rDto.setStatus(rev.getStatus());
            rDto.setSubtotal(rev.getSubtotal());
            rDto.setTaxTotal(rev.getTaxTotal());
            rDto.setGrandTotal(rev.getTotalAmount());
            rDto.setValidUntil(rev.getValidUntil());
            rDto.setNotes(rev.getNotes());
            rDto.setCreatedAt(rev.getCreatedAt());

            List<QuotationRevisionItem> revItems = itemsByRevisionId.getOrDefault(rev.getId(), Collections.emptyList());
            rDto.setItems(revItems.stream().map(it -> {
                QuotationItemDTO itDto = new QuotationItemDTO();
                itDto.setId(it.getId());
                itDto.setSellerInventoryId(it.getSellerInventory().getId());
                itDto.setProductId(it.getProduct().getId());
                itDto.setProductName(it.getProduct().getBrandName());
                itDto.setQuantity(it.getQuantity());
                itDto.setUnitPrice(it.getUnitPrice());
                itDto.setHsnCode(it.getHsnCode());
                itDto.setTaxJurisdiction(it.getTaxJurisdiction());
                itDto.setCgstRate(it.getCgstRate());
                itDto.setSgstRate(it.getSgstRate());
                itDto.setUtgstRate(it.getUtgstRate());
                itDto.setIgstRate(it.getIgstRate());
                itDto.setTaxRate(it.getCgstRate().add(it.getSgstRate()).add(it.getUtgstRate()).add(it.getIgstRate()));
                itDto.setTaxAmount(it.getTaxAmount());
                itDto.setLineTotal(it.getLineTotal());

                String label;
                if (it.getIgstRate().compareTo(BigDecimal.ZERO) > 0) {
                    label = "IGST";
                } else if (it.getUtgstRate().compareTo(BigDecimal.ZERO) > 0) {
                    label = "CGST + UTGST";
                } else if (it.getSgstRate().compareTo(BigDecimal.ZERO) > 0) {
                    label = "CGST + SGST";
                } else {
                    label = "EXEMPT_0%";
                }
                itDto.setTaxComponentLabel(label);
                return itDto;
            }).collect(Collectors.toList()));

            return rDto;
        }).collect(Collectors.toList());

        dto.setAllRevisions(revDtos);
        if (!revDtos.isEmpty()) {
            dto.setCurrentRevision(revDtos.get(revDtos.size() - 1));
        }

        return dto;
    }
}
