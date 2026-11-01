package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.*;
import com.pomegranate.backend.entity.AuditLog;
import com.pomegranate.backend.entity.Scan;
import com.pomegranate.backend.entity.User;
import com.pomegranate.backend.entity.marketplace.*;
import com.pomegranate.backend.exception.BadRequestException;
import com.pomegranate.backend.exception.ForbiddenException;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.repository.AuditLogRepository;
import com.pomegranate.backend.repository.ScanRepository;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.repository.marketplace.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
public class TreatmentRequestServiceImpl implements TreatmentRequestService {

    private static final Logger log = LoggerFactory.getLogger(TreatmentRequestServiceImpl.class);

    private final TreatmentRequestRepository treatmentRequestRepository;
    private final FarmerConsentRepository farmerConsentRepository;
    private final TreatmentRequestSellerMatchRepository matchRepository;
    private final ProductCategoryRepository categoryRepository;
    private final SellerRepository sellerRepository;
    private final SellerCategoryAuthorizationRepository sellerCategoryAuthRepository;
    private final UserRepository userRepository;
    private final ScanRepository scanRepository;
    private final AuditLogRepository auditLogRepository;
    private final NotificationService notificationService;

    public TreatmentRequestServiceImpl(
            TreatmentRequestRepository treatmentRequestRepository,
            FarmerConsentRepository farmerConsentRepository,
            TreatmentRequestSellerMatchRepository matchRepository,
            ProductCategoryRepository categoryRepository,
            SellerRepository sellerRepository,
            SellerCategoryAuthorizationRepository sellerCategoryAuthRepository,
            UserRepository userRepository,
            ScanRepository scanRepository,
            AuditLogRepository auditLogRepository,
            NotificationService notificationService) {
        this.treatmentRequestRepository = treatmentRequestRepository;
        this.farmerConsentRepository = farmerConsentRepository;
        this.matchRepository = matchRepository;
        this.categoryRepository = categoryRepository;
        this.sellerRepository = sellerRepository;
        this.sellerCategoryAuthRepository = sellerCategoryAuthRepository;
        this.userRepository = userRepository;
        this.scanRepository = scanRepository;
        this.auditLogRepository = auditLogRepository;
        this.notificationService = notificationService;
    }

    private User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    private Seller getActiveSellerByUsername(String username) {
        User user = getUserByUsername(username);
        return sellerRepository.findByUserIdAndActiveTrue(user.getId())
                .orElseThrow(() -> new ForbiddenException("Access denied: Active seller profile required"));
    }

    @Override
    @Transactional
    public TreatmentRequestResponse createTreatmentRequest(TreatmentRequestCreateRequest request, String farmerUsername) {
        User farmer = getUserByUsername(farmerUsername);

        ProductCategory category = categoryRepository.findById(request.getRequiredCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Product category not found with ID: " + request.getRequiredCategoryId()));

        if (!category.isActive()) {
            throw new BadRequestException("Requested product category is currently inactive: " + category.getName());
        }

        Scan originatingScan = null;
        if (request.getOriginatingScanId() != null) {
            originatingScan = scanRepository.findByIdWithDetails(request.getOriginatingScanId())
                    .orElseThrow(() -> new ResourceNotFoundException("Scan not found with ID: " + request.getOriginatingScanId()));

            // IDOR Protection: Farmer can only reference their own scan
            if (!originatingScan.getUser().getId().equals(farmer.getId())) {
                throw new ForbiddenException("Access denied: You do not own the specified diagnostic scan");
            }
        }

        TreatmentRequest tr = new TreatmentRequest();
        tr.setFarmerUser(farmer);
        tr.setOriginatingScan(originatingScan);
        tr.setRequiredCategory(category);
        tr.setTargetDiseaseKey(request.getTargetDiseaseKey());
        tr.setCropStage(request.getCropStage());
        tr.setOrchardAreaAcres(request.getOrchardAreaAcres());
        tr.setProblemDescription(request.getProblemDescription().trim());
        tr.setQuantityNeeded(request.getQuantityNeeded() != null ? request.getQuantityNeeded().trim() : null);
        tr.setPreferredFulfillmentMode(request.getPreferredFulfillmentMode() != null ? request.getPreferredFulfillmentMode() : FulfillmentMode.ANY);
        tr.setDeliveryDistrict(request.getDeliveryDistrict().trim());
        tr.setDeliveryTaluka(request.getDeliveryTaluka().trim());
        tr.setDeliveryPincode(request.getDeliveryPincode().trim());

        String verifiedState = PostalJurisdictionValidator.validateAndVerifyDeliveryState(
                request.getDeliveryStateCode(), request.getDeliveryPincode().trim());
        tr.setDeliveryStateCode(verifiedState);

        tr.setUrgencyLevel(request.getUrgencyLevel() != null ? request.getUrgencyLevel() : UrgencyLevel.NORMAL);
        tr.setStatus(TreatmentRequestStatus.MATCHING);

        TreatmentRequest saved = treatmentRequestRepository.save(tr);

        // Deterministic Server-Side Seller Matching
        List<TreatmentRequestSellerMatch> matches = matchEligibleSellers(saved, category, originatingScan);
        saved.setMatches(matches);

        // Audit Log
        if (auditLogRepository != null) {
            auditLogRepository.save(new AuditLog(
                    farmer,
                    "TREATMENT_REQUEST_CREATED",
                    "TREATMENT_REQUEST",
                    saved.getId(),
                    null,
                    "Created treatment request #" + saved.getId() + " with " + matches.size() + " eligible sellers matched"
            ));
        }

        log.info("TreatmentRequest #{} created by farmer '{}' (Matches: {})", saved.getId(), farmerUsername, matches.size());

        for (TreatmentRequestSellerMatch m : matches) {
            if (m.getSeller() != null && m.getSeller().getUser() != null) {
                notificationService.sendNotification(
                        m.getSeller().getUser(),
                        "TREATMENT_REQUEST_MATCHED",
                        "New Matching Treatment Request",
                        "A new treatment request #" + saved.getId() + " matching your authorized categories was posted in " + saved.getDeliveryDistrict(),
                        "TREATMENT_REQUEST",
                        saved.getId()
                );
            }
        }

        return TreatmentRequestResponse.fromEntity(saved);
    }

    private List<TreatmentRequestSellerMatch> matchEligibleSellers(TreatmentRequest request, ProductCategory category, Scan originatingScan) {
        List<SellerCategoryAuthorization> authorizations = sellerCategoryAuthRepository.findByCategoryIdAndActiveTrue(category.getId());
        List<TreatmentRequestSellerMatch> matches = new ArrayList<>();

        for (SellerCategoryAuthorization auth : authorizations) {
            Seller seller = auth.getSeller();

            // 1. Seller profile must be approved and active
            if (seller == null || !seller.isActive()) {
                continue;
            }

            // 2. Underlying license must be unexpired
            if (auth.getLicense() != null && auth.getLicense().getValidUntil().isBefore(LocalDate.now())) {
                continue;
            }

            // 3. Location / Service Area compatibility
            // Direct district match OR seller provides delivery
            boolean districtMatch = seller.getDistrict().equalsIgnoreCase(request.getDeliveryDistrict());
            boolean deliveryCovers = seller.isSupportsDelivery();

            if (!districtMatch && !deliveryCovers) {
                continue;
            }

            Double distanceKm = null;
            if (originatingScan != null && originatingScan.getLatitude() != null && originatingScan.getLongitude() != null
                    && seller.getLatitude() != null && seller.getLongitude() != null) {
                distanceKm = calculateDistanceKm(
                        originatingScan.getLatitude(), originatingScan.getLongitude(),
                        seller.getLatitude(), seller.getLongitude()
                );
            }

            TreatmentRequestSellerMatch match = new TreatmentRequestSellerMatch(request, seller, category, distanceKm);
            matches.add(matchRepository.save(match));
        }

        return matches;
    }

    private Double calculateDistanceKm(Double lat1, Double lon1, Double lat2, Double lon2) {
        if (lat1 == null || lon1 == null || lat2 == null || lon2 == null) {
            return null;
        }
        final int R = 6371; // Earth radius in km
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return Math.round(R * c * 100.0) / 100.0;
    }

    @Override
    @Transactional
    public TreatmentRequestResponse grantConsent(Long requestId, FarmerConsentGrantRequest request, String farmerUsername, String clientIp) {
        User farmer = getUserByUsername(farmerUsername);
        TreatmentRequest tr = treatmentRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Treatment request not found with ID: " + requestId));

        // Anti-IDOR Defense: Only owning farmer can grant consent
        if (!tr.getFarmerUser().getId().equals(farmer.getId())) {
            throw new ForbiddenException("Access denied: You do not own this treatment request");
        }

        List<TreatmentRequestSellerMatch> existingMatches = matchRepository.findByTreatmentRequestId(requestId);

        // Never trust arbitrary seller IDs supplied by client:
        // Validate each selected seller was actually matched and is still eligible
        if (request.getSelectedSellerIds() != null && !request.getSelectedSellerIds().isEmpty()) {
            Set<Long> matchedSellerIds = new HashSet<>();
            for (TreatmentRequestSellerMatch m : existingMatches) {
                matchedSellerIds.add(m.getSeller().getId());
            }

            for (Long selectedSellerId : request.getSelectedSellerIds()) {
                if (!matchedSellerIds.contains(selectedSellerId)) {
                    throw new BadRequestException("Selected seller ID is not an eligible matched seller for this request: " + selectedSellerId);
                }
            }

            // For sellers not selected, update matchStatus to DECLINED
            for (TreatmentRequestSellerMatch m : existingMatches) {
                if (!request.getSelectedSellerIds().contains(m.getSeller().getId())) {
                    m.setMatchStatus(SellerMatchStatus.DECLINED);
                    m.setSellerResponseNotes("Excluded from farmer consent selection");
                    matchRepository.save(m);
                }
            }
        }

        // Preserve consent history: supersede any prior active consent
        farmerConsentRepository.findFirstByTreatmentRequestIdAndStatusOrderByGrantedAtDesc(requestId, ConsentStatus.ACTIVE)
                .ifPresent(existing -> {
                    existing.setStatus(ConsentStatus.REVOKED);
                    existing.setRevokedAt(Instant.now());
                    existing.setRevocationReason("Superseded by new consent grant");
                    farmerConsentRepository.save(existing);
                });

        int validityDays = (request.getValidityDays() != null && request.getValidityDays() > 0) ? request.getValidityDays() : 14;

        FarmerConsent consent = new FarmerConsent();
        consent.setTreatmentRequest(tr);
        consent.setFarmerUser(farmer);
        consent.setPurpose(request.getPurpose() != null ? request.getPurpose().trim() : "Seller Treatment Quotation and Sourcing");
        consent.setShareProblemDescription(request.getShareProblemDescription() != null ? request.getShareProblemDescription() : true);
        consent.setShareLocation(request.getShareLocation() != null ? request.getShareLocation() : true);
        consent.setSharePhoneNumber(request.getSharePhoneNumber() != null ? request.getSharePhoneNumber() : false);
        consent.setShareExactAddress(request.getShareExactAddress() != null ? request.getShareExactAddress() : false);
        consent.setShareDiagnosisSummary(request.getShareDiagnosisSummary() != null ? request.getShareDiagnosisSummary() : false);
        consent.setShareCropImages(request.getShareCropImages() != null ? request.getShareCropImages() : false);
        consent.setStatus(ConsentStatus.ACTIVE);
        consent.setIpAddress(clientIp);
        consent.setGrantedAt(Instant.now());
        consent.setExpiresAt(Instant.now().plus(Duration.ofDays(validityDays)));

        FarmerConsent savedConsent = farmerConsentRepository.save(consent);
        if (tr.getConsents() != null) {
            tr.getConsents().add(savedConsent);
        }

        tr.setStatus(TreatmentRequestStatus.CONSENT_GRANTED);
        TreatmentRequest updated = treatmentRequestRepository.save(tr);

        if (auditLogRepository != null) {
            auditLogRepository.save(new AuditLog(
                    farmer,
                    "FARMER_CONSENT_GRANTED",
                    "FARMER_CONSENT",
                    consent.getId(),
                    clientIp,
                    "Farmer granted consent for request #" + requestId + " (Valid for " + validityDays + " days)"
            ));
        }

        log.info("Farmer '{}' granted consent for request #{} (Consent ID #{})", farmerUsername, requestId, consent.getId());
        return TreatmentRequestResponse.fromEntity(updated);
    }

    @Override
    @Transactional
    public TreatmentRequestResponse revokeConsent(Long requestId, FarmerConsentRevokeRequest request, String farmerUsername, String clientIp) {
        User farmer = getUserByUsername(farmerUsername);
        TreatmentRequest tr = treatmentRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Treatment request not found with ID: " + requestId));

        if (!tr.getFarmerUser().getId().equals(farmer.getId())) {
            throw new ForbiddenException("Access denied: You do not own this treatment request");
        }

        FarmerConsent activeConsent = farmerConsentRepository.findFirstByTreatmentRequestIdAndStatusOrderByGrantedAtDesc(requestId, ConsentStatus.ACTIVE)
                .orElseThrow(() -> new BadRequestException("No active consent found for treatment request #" + requestId));

        activeConsent.setStatus(ConsentStatus.REVOKED);
        activeConsent.setRevokedAt(Instant.now());
        activeConsent.setRevocationReason(request != null && request.getReason() != null ? request.getReason().trim() : "Revoked by farmer");
        farmerConsentRepository.save(activeConsent);

        tr.setStatus(TreatmentRequestStatus.CANCELLED);
        TreatmentRequest updated = treatmentRequestRepository.save(tr);

        if (auditLogRepository != null) {
            auditLogRepository.save(new AuditLog(
                    farmer,
                    "FARMER_CONSENT_REVOKED",
                    "FARMER_CONSENT",
                    activeConsent.getId(),
                    clientIp,
                    "Consent revoked for request #" + requestId + ". Reason: " + activeConsent.getRevocationReason()
            ));
        }

        log.info("Farmer '{}' revoked consent for request #{}", farmerUsername, requestId);
        return TreatmentRequestResponse.fromEntity(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TreatmentRequestResponse> getFarmerRequests(String farmerUsername, Pageable pageable) {
        User farmer = getUserByUsername(farmerUsername);
        return treatmentRequestRepository.findByFarmerUserId(farmer.getId(), pageable)
                .map(TreatmentRequestResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public TreatmentRequestResponse getFarmerRequestById(Long requestId, String farmerUsername) {
        User farmer = getUserByUsername(farmerUsername);
        TreatmentRequest tr = treatmentRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Treatment request not found with ID: " + requestId));

        if (!tr.getFarmerUser().getId().equals(farmer.getId())) {
            throw new ForbiddenException("Access denied: You do not own this treatment request");
        }

        return TreatmentRequestResponse.fromEntity(tr);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SellerMatchResponse> getMatchedSellersForRequest(Long requestId, String farmerUsername) {
        User farmer = getUserByUsername(farmerUsername);
        TreatmentRequest tr = treatmentRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Treatment request not found with ID: " + requestId));

        if (!tr.getFarmerUser().getId().equals(farmer.getId())) {
            throw new ForbiddenException("Access denied: You do not own this treatment request");
        }

        return matchRepository.findByTreatmentRequestId(requestId).stream()
                .map(SellerMatchResponse::fromEntity)
                .toList();
    }

    private void validateSellerEligibilityForRequest(Seller seller, TreatmentRequest tr, TreatmentRequestSellerMatch match) {
        // 1. Seller profile must be active
        if (seller == null || !seller.isActive()) {
            throw new ForbiddenException("Access denied: Seller profile is inactive or suspended");
        }

        // 2. Match must not be declined / excluded
        if (match == null || match.getMatchStatus() == SellerMatchStatus.DECLINED) {
            throw new ForbiddenException("Access denied: You are excluded or have declined this treatment request");
        }

        // 3. Category authorization must be active
        Long categoryId = tr.getRequiredCategory().getId();
        SellerCategoryAuthorization auth = sellerCategoryAuthRepository
                .findBySellerIdAndCategoryIdAndActiveTrue(seller.getId(), categoryId)
                .orElseThrow(() -> new ForbiddenException("Access denied: Seller category authorization is not active for this category"));

        // 4. Underlying statutory license must be valid and not expired
        if (auth.getLicense() != null && auth.getLicense().getValidUntil() != null
                && auth.getLicense().getValidUntil().isBefore(LocalDate.now())) {
            throw new ForbiddenException("Access denied: Statutory license for this product category has expired");
        }
    }

    private boolean isSellerEligibleForRequest(Seller seller, TreatmentRequest tr, TreatmentRequestSellerMatch match) {
        if (seller == null || !seller.isActive()) {
            return false;
        }
        if (match == null || match.getMatchStatus() == SellerMatchStatus.DECLINED) {
            return false;
        }
        Long categoryId = tr.getRequiredCategory().getId();
        Optional<SellerCategoryAuthorization> authOpt = sellerCategoryAuthRepository
                .findBySellerIdAndCategoryIdAndActiveTrue(seller.getId(), categoryId);
        if (authOpt.isEmpty()) {
            return false;
        }
        SellerCategoryAuthorization auth = authOpt.get();
        if (auth.getLicense() != null && auth.getLicense().getValidUntil() != null
                && auth.getLicense().getValidUntil().isBefore(LocalDate.now())) {
            return false;
        }
        return true;
    }

    private FarmerConsent validateActiveConsentForSeller(Long requestId, TreatmentRequest tr) {
        FarmerConsent consent = farmerConsentRepository
                .findFirstByTreatmentRequestIdAndStatusOrderByGrantedAtDesc(requestId, ConsentStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("Access denied: Active farmer consent is required"));

        if (!consent.isCurrentlyActive()) {
            throw new ForbiddenException("Access denied: Farmer consent has expired or was revoked");
        }

        if (tr.getStatus() == TreatmentRequestStatus.CANCELLED || tr.getStatus() == TreatmentRequestStatus.CLOSED) {
            throw new ForbiddenException("Access denied: Treatment request is " + tr.getStatus());
        }

        return consent;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SellerTreatmentRequestSummaryResponse> getMatchedRequestsForSeller(String sellerUsername, Pageable pageable) {
        Seller seller = getActiveSellerByUsername(sellerUsername);

        Page<TreatmentRequestSellerMatch> matches = matchRepository.findBySellerId(seller.getId(), pageable);

        // Filter: Request must have active consent, eligible seller state, and not be closed/cancelled/matching
        List<SellerTreatmentRequestSummaryResponse> disclosed = new ArrayList<>();
        for (TreatmentRequestSellerMatch match : matches.getContent()) {
            TreatmentRequest tr = match.getTreatmentRequest();

            // Seller cannot see request if match was declined or request closed/cancelled/matching
            if (match.getMatchStatus() == SellerMatchStatus.DECLINED ||
                    tr.getStatus() == TreatmentRequestStatus.CLOSED ||
                    tr.getStatus() == TreatmentRequestStatus.CANCELLED ||
                    tr.getStatus() == TreatmentRequestStatus.MATCHING) {
                continue;
            }

            // Dynamic eligibility check: must still have active category auth and unexpired license
            if (!isSellerEligibleForRequest(seller, tr, match)) {
                continue;
            }

            // Check active consent
            Optional<FarmerConsent> activeConsent = farmerConsentRepository
                    .findFirstByTreatmentRequestIdAndStatusOrderByGrantedAtDesc(tr.getId(), ConsentStatus.ACTIVE);

            if (activeConsent.isPresent() && activeConsent.get().isCurrentlyActive()) {
                disclosed.add(SellerTreatmentRequestSummaryResponse.fromMatch(match));
            }
        }

        return new PageImpl<>(disclosed, pageable, disclosed.size());
    }

    @Override
    @Transactional
    public SellerTreatmentRequestDetailResponse getRequestDetailForSeller(Long requestId, String sellerUsername, String clientIp) {
        Seller seller = getActiveSellerByUsername(sellerUsername);

        TreatmentRequestSellerMatch match = matchRepository.findByTreatmentRequestIdAndSellerId(requestId, seller.getId())
                .orElseThrow(() -> new ForbiddenException("Access denied: You have not been matched to this treatment request"));

        TreatmentRequest tr = match.getTreatmentRequest();

        // 1. Dynamic seller eligibility validation (seller active, match not declined, category auth active, license unexpired)
        validateSellerEligibilityForRequest(seller, tr, match);

        // 2. Consent Enforcement & Request Lifecycle (not cancelled/closed, active unexpired consent)
        FarmerConsent consent = validateActiveConsentForSeller(requestId, tr);

        // 3. Audit Log: Immutable access tracking
        if (auditLogRepository != null) {
            auditLogRepository.save(new AuditLog(
                    seller.getUser(),
                    "SELLER_REQUEST_VIEW",
                    "TREATMENT_REQUEST",
                    requestId,
                    clientIp,
                    "Disclosed treatment request #" + requestId + " to seller #" + seller.getId()
            ));
        }

        log.info("TreatmentRequest #{} detail disclosed to seller #{} ('{}')", requestId, seller.getId(), seller.getBusinessName());
        return SellerTreatmentRequestDetailResponse.fromMatchAndConsent(match, consent);
    }

    @Override
    @Transactional
    public SellerMatchResponse respondToRequest(Long requestId, SellerRespondMatchRequest request, String sellerUsername) {
        Seller seller = getActiveSellerByUsername(sellerUsername);

        TreatmentRequestSellerMatch match = matchRepository.findByTreatmentRequestIdAndSellerId(requestId, seller.getId())
                .orElseThrow(() -> new ForbiddenException("Access denied: You have not been matched to this treatment request"));

        TreatmentRequest tr = match.getTreatmentRequest();

        // 1. Dynamic seller eligibility validation (seller active, match not declined, category auth active, license unexpired)
        validateSellerEligibilityForRequest(seller, tr, match);

        // 2. Consent Enforcement & Request Lifecycle (not cancelled/closed, active unexpired consent)
        validateActiveConsentForSeller(requestId, tr);

        match.setMatchStatus(request.getResponse());
        match.setSellerResponseNotes(request.getNotes() != null ? request.getNotes().trim() : null);
        match.setSellerRespondedAt(Instant.now());

        TreatmentRequestSellerMatch updated = matchRepository.save(match);

        if (auditLogRepository != null) {
            auditLogRepository.save(new AuditLog(
                    seller.getUser(),
                    "SELLER_MATCH_RESPONSE",
                    "SELLER_MATCH",
                    match.getId(),
                    null,
                    "Seller #" + seller.getId() + " responded " + request.getResponse() + " for request #" + requestId
            ));
        }

        log.info("Seller #{} responded {} for request #{}", seller.getId(), request.getResponse(), requestId);
        return SellerMatchResponse.fromEntity(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TreatmentRequestResponse> getAllRequestsForAdmin(TreatmentRequestStatus status, Pageable pageable) {
        if (status != null) {
            return treatmentRequestRepository.findByStatus(status, pageable)
                    .map(TreatmentRequestResponse::fromEntity);
        }
        return treatmentRequestRepository.findAll(pageable)
                .map(TreatmentRequestResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public TreatmentRequestResponse getRequestByIdForAdmin(Long requestId) {
        TreatmentRequest tr = treatmentRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Treatment request not found with ID: " + requestId));
        return TreatmentRequestResponse.fromEntity(tr);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FarmerConsentResponse> getConsentHistoryForAdmin(Long requestId) {
        treatmentRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Treatment request not found with ID: " + requestId));
        return farmerConsentRepository.findByTreatmentRequestIdOrderByGrantedAtDesc(requestId).stream()
                .map(FarmerConsentResponse::fromEntity)
                .toList();
    }
}
