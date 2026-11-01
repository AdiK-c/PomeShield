package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.*;
import com.pomegranate.backend.entity.AuditLog;
import com.pomegranate.backend.entity.Role;
import com.pomegranate.backend.entity.User;
import com.pomegranate.backend.entity.marketplace.*;
import com.pomegranate.backend.exception.BadRequestException;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.repository.AuditLogRepository;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.repository.marketplace.OrderRepository;
import com.pomegranate.backend.repository.marketplace.ProductCategoryRepository;
import com.pomegranate.backend.repository.marketplace.SellerApplicationRepository;
import com.pomegranate.backend.repository.marketplace.SellerCategoryAuthorizationRepository;
import com.pomegranate.backend.repository.marketplace.SellerInventoryRepository;
import com.pomegranate.backend.repository.marketplace.SellerLicenseRepository;
import com.pomegranate.backend.repository.marketplace.SellerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Service
public class SellerServiceImpl implements SellerService {

    private static final Logger log = LoggerFactory.getLogger(SellerServiceImpl.class);

    private final SellerApplicationRepository applicationRepository;
    private final SellerRepository sellerRepository;
    private final SellerLicenseRepository licenseRepository;
    private final UserRepository userRepository;
    private final LicenseStorageService licenseStorageService;
    private final ProductCategoryRepository categoryRepository;
    private final SellerCategoryAuthorizationRepository authorizationRepository;
    private final AuditLogRepository auditLogRepository;
    private final NotificationService notificationService;
    private final SellerInventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;

    @Autowired
    public SellerServiceImpl(SellerApplicationRepository applicationRepository,
                             SellerRepository sellerRepository,
                             SellerLicenseRepository licenseRepository,
                             UserRepository userRepository,
                             LicenseStorageService licenseStorageService,
                             ProductCategoryRepository categoryRepository,
                             SellerCategoryAuthorizationRepository authorizationRepository,
                             AuditLogRepository auditLogRepository,
                             NotificationService notificationService,
                             SellerInventoryRepository inventoryRepository,
                             OrderRepository orderRepository) {
        this.applicationRepository = applicationRepository;
        this.sellerRepository = sellerRepository;
        this.licenseRepository = licenseRepository;
        this.userRepository = userRepository;
        this.licenseStorageService = licenseStorageService;
        this.categoryRepository = categoryRepository;
        this.authorizationRepository = authorizationRepository;
        this.auditLogRepository = auditLogRepository;
        this.notificationService = notificationService;
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
    }

    @Override
    @Transactional
    public SellerApplicationResponse submitApplication(SellerApplicationRequest request, String username) {
        User applicant = getUserByUsername(username);

        // Check if user already has an active verified seller profile
        if (sellerRepository.existsByUserIdAndActiveTrue(applicant.getId())) {
            throw new BadRequestException("User already has an active verified seller profile");
        }

        // Check if applicant already has a pending application
        boolean hasPending = applicationRepository.existsByApplicantIdAndApplicationStatusIn(
                applicant.getId(),
                Arrays.asList(ApplicationStatus.SUBMITTED, ApplicationStatus.UNDER_REVIEW)
        );
        if (hasPending) {
            throw new BadRequestException("A seller application is already pending review for this user account");
        }

        // Check if trade license number is already used
        if (applicationRepository.existsByTradeLicenseNumber(request.getTradeLicenseNumber())
                || sellerRepository.existsByTradeLicenseNumber(request.getTradeLicenseNumber())) {
            throw new BadRequestException("Trade license number " + request.getTradeLicenseNumber() + " is already registered in the system");
        }

        SellerApplication app = new SellerApplication();
        app.setApplicant(applicant);
        app.setBusinessName(request.getBusinessName());
        app.setTradeLicenseNumber(request.getTradeLicenseNumber());
        app.setGstin(request.getGstin());
        app.setStoreAddress(request.getStoreAddress());
        app.setDistrict(request.getDistrict());
        app.setTaluka(request.getTaluka());
        app.setPincode(request.getPincode());
        app.setLatitude(request.getLatitude());
        app.setLongitude(request.getLongitude());
        app.setSupportsDelivery(request.isSupportsDelivery());
        app.setDeliveryRadiusKm(request.getDeliveryRadiusKm() != null ? request.getDeliveryRadiusKm() : 0.0);
        app.setApplicationStatus(ApplicationStatus.SUBMITTED);
        app.setCreatedAt(Instant.now());
        app.setUpdatedAt(Instant.now());

        SellerApplication saved = applicationRepository.save(app);
        log.info("Seller application #{} submitted by user '{}'", saved.getId(), username);

        notificationService.notifyAdmins(
                "SELLER_APP_SUBMITTED",
                "New Dealer Application",
                "Seller application #" + saved.getId() + " submitted by '" + username + "' (" + saved.getBusinessName() + ")",
                "SELLER_APPLICATION",
                saved.getId()
        );

        return SellerApplicationResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public SellerLicenseResponse uploadLicense(Long applicationId, SellerLicenseUploadRequest request, MultipartFile file, String username) {
        User user = getUserByUsername(username);
        SellerApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller application not found with ID: " + applicationId));

        // Ownership check: applicant must own the application (or be admin)
        if (!app.getApplicant().getId().equals(user.getId()) && user.getRole() != Role.ROLE_ADMIN) {
            throw new AccessDeniedException("Access denied: You are not authorized to upload licenses for this application");
        }

        // Status check: can only upload to SUBMITTED or UNDER_REVIEW applications
        if (app.getApplicationStatus() == ApplicationStatus.APPROVED || app.getApplicationStatus() == ApplicationStatus.REJECTED) {
            throw new BadRequestException("Cannot upload licenses to an application in status: " + app.getApplicationStatus());
        }

        // Date validity check
        if (request.getValidUntil().isBefore(request.getValidFrom())) {
            throw new BadRequestException("License validity end date cannot precede the issuing date");
        }
        if (request.getValidUntil().isBefore(LocalDate.now())) {
            throw new BadRequestException("License validity end date cannot be in the past");
        }

        // Secure file storage
        String storedPath = licenseStorageService.storeLicenseDocument(file);

        SellerLicense license = new SellerLicense();
        license.setApplication(app);
        license.setLicenseType(request.getLicenseType());
        license.setLicenseNumber(request.getLicenseNumber());
        license.setIssuingAuthority(request.getIssuingAuthority());
        license.setValidFrom(request.getValidFrom());
        license.setValidUntil(request.getValidUntil());
        license.setDocumentFilePath(storedPath);
        license.setVerified(false);
        license.setCreatedAt(Instant.now());

        SellerLicense savedLicense = licenseRepository.save(license);
        log.info("Statutory license #{} ({}) uploaded for application #{}", savedLicense.getId(), license.getLicenseType(), applicationId);
        return SellerLicenseResponse.fromEntity(savedLicense);
    }

    @Override
    @Transactional(readOnly = true)
    public SellerApplicationResponse getMyApplication(String username) {
        User user = getUserByUsername(username);
        SellerApplication app = applicationRepository.findTopByApplicantIdOrderByIdDesc(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No seller application found for user: " + username));
        return SellerApplicationResponse.fromEntity(app);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SellerApplicationResponse> getApplicationsForAdmin(ApplicationStatus status, String district, Pageable pageable) {
        Page<SellerApplication> page;
        if (status != null && district != null && !district.isBlank()) {
            page = applicationRepository.findByApplicationStatusAndDistrictIgnoreCase(status, district.trim(), pageable);
        } else if (status != null) {
            page = applicationRepository.findByApplicationStatus(status, pageable);
        } else if (district != null && !district.isBlank()) {
            page = applicationRepository.findByDistrictIgnoreCase(district.trim(), pageable);
        } else {
            page = applicationRepository.findAll(pageable);
        }
        return page.map(SellerApplicationResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public SellerApplicationResponse getApplicationByIdForAdmin(Long applicationId) {
        SellerApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller application not found with ID: " + applicationId));
        return SellerApplicationResponse.fromEntity(app);
    }

    @Override
    @Transactional
    public SellerApplicationResponse reviewApplication(Long applicationId, AdminReviewRequest reviewRequest, String adminUsername) {
        User admin = getUserByUsername(adminUsername);
        SellerApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller application not found with ID: " + applicationId));

        ApplicationStatus targetStatus = reviewRequest.getDecision();

        if (targetStatus == ApplicationStatus.APPROVED) {
            if (app.getApplicationStatus() != ApplicationStatus.SUBMITTED && app.getApplicationStatus() != ApplicationStatus.UNDER_REVIEW) {
                throw new BadRequestException("Only applications in SUBMITTED or UNDER_REVIEW state can be approved. Current status: " + app.getApplicationStatus());
            }

            // Ensure at least one statutory license has been uploaded
            List<SellerLicense> licenses = licenseRepository.findByApplicationId(app.getId());
            if (licenses.isEmpty()) {
                throw new BadRequestException("Application cannot be approved without at least one uploaded statutory retail license");
            }

            app.setApplicationStatus(ApplicationStatus.APPROVED);
            app.setReviewedByAdmin(admin);
            app.setReviewedAt(Instant.now());
            app.setAdminReviewNotes(reviewRequest.getAdminNotes());

            // Create or update Seller profile
            Seller seller = sellerRepository.findByUserId(app.getApplicant().getId())
                    .orElseGet(() -> {
                        Seller newSeller = new Seller();
                        newSeller.setUser(app.getApplicant());
                        newSeller.setApplication(app);
                        return newSeller;
                    });

            seller.setBusinessName(app.getBusinessName());
            seller.setTradeLicenseNumber(app.getTradeLicenseNumber());
            seller.setGstin(app.getGstin());
            if (app.getGstin() != null && app.getGstin().trim().length() >= 2) {
                String prefix = app.getGstin().trim().substring(0, 2);
                if (prefix.matches("\\d{2}")) {
                    seller.setGstStateCode(prefix);
                }
            }
            seller.setStoreAddress(app.getStoreAddress());
            seller.setDistrict(app.getDistrict());
            seller.setTaluka(app.getTaluka());
            seller.setPincode(app.getPincode());
            seller.setLatitude(app.getLatitude());
            seller.setLongitude(app.getLongitude());
            seller.setSupportsDelivery(app.isSupportsDelivery());
            seller.setDeliveryRadiusKm(app.getDeliveryRadiusKm());
            seller.setActive(true);
            seller.setVerifiedAt(Instant.now());

            Seller savedSeller = sellerRepository.save(seller);

            // Mark licenses as verified and link to seller profile
            for (SellerLicense lic : licenses) {
                lic.setVerified(true);
                lic.setVerifiedAt(Instant.now());
                lic.setSeller(savedSeller);
                licenseRepository.save(lic);
            }

            // Sync category authorizations
            syncSellerCategoryAuthorizations(savedSeller, licenses, reviewRequest.getAuthorizedCategories());

            if (auditLogRepository != null) {
                auditLogRepository.save(new AuditLog(admin, "SELLER_REVIEW_APPROVED", "SELLER_APPLICATION", app.getId(), null,
                        "Admin approved seller application and reviewed " + licenses.size() + " statutory license document(s). Notes: " + reviewRequest.getAdminNotes()));
            }

            log.info("Application #{} APPROVED by admin '{}'. Seller profile #{} activated for user '{}'",
                    app.getId(), adminUsername, savedSeller.getId(), app.getApplicant().getUsername());

        } else if (targetStatus == ApplicationStatus.REJECTED) {
            app.setApplicationStatus(ApplicationStatus.REJECTED);
            app.setReviewedByAdmin(admin);
            app.setReviewedAt(Instant.now());
            app.setAdminReviewNotes(reviewRequest.getAdminNotes());
            log.info("Application #{} REJECTED by admin '{}'", app.getId(), adminUsername);

        } else if (targetStatus == ApplicationStatus.UNDER_REVIEW) {
            app.setApplicationStatus(ApplicationStatus.UNDER_REVIEW);
            app.setReviewedByAdmin(admin);
            app.setAdminReviewNotes(reviewRequest.getAdminNotes());
            log.info("Application #{} moved to UNDER_REVIEW by admin '{}'", app.getId(), adminUsername);

        } else if (targetStatus == ApplicationStatus.SUSPENDED) {
            app.setApplicationStatus(ApplicationStatus.SUSPENDED);
            app.setReviewedByAdmin(admin);
            app.setReviewedAt(Instant.now());
            app.setAdminReviewNotes(reviewRequest.getAdminNotes());

            // Immediately deactivate seller profile
            sellerRepository.findByUserId(app.getApplicant().getId()).ifPresent(seller -> {
                seller.setActive(false);
                sellerRepository.save(seller);
                log.info("Seller profile #{} suspended for user '{}'", seller.getId(), app.getApplicant().getUsername());
            });
        } else {
            throw new BadRequestException("Unsupported review decision: " + targetStatus);
        }

        SellerApplication updated = applicationRepository.save(app);

        String notifEvent = "SELLER_APP_" + targetStatus.name();
        String notifTitle = targetStatus == ApplicationStatus.APPROVED ? "Dealer Application Approved"
                : (targetStatus == ApplicationStatus.REJECTED ? "Dealer Application Rejected" : "Dealer Application Suspended");
        String notifMsg = targetStatus == ApplicationStatus.APPROVED
                ? "Your dealer onboarding application #" + updated.getId() + " has been approved! You now have full seller marketplace access."
                : (targetStatus == ApplicationStatus.REJECTED ? "Your dealer onboarding application was rejected: " + updated.getAdminReviewNotes()
                : "Your dealer application has been suspended.");
        notificationService.sendNotification(updated.getApplicant(), notifEvent, notifTitle, notifMsg, "SELLER_APPLICATION", updated.getId());

        return SellerApplicationResponse.fromEntity(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public SellerProfileResponse getSellerProfile(String username) {
        User user = getUserByUsername(username);
        Seller seller = sellerRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No seller profile found for user: " + username));

        if (!seller.isActive()) {
            throw new AccessDeniedException("Access denied: Your seller account is currently inactive or suspended");
        }

        return SellerProfileResponse.fromEntity(seller);
    }

    @Override
    @Transactional(readOnly = true)
    public SellerDashboardDTO getSellerDashboard(String username) {
        User user = getUserByUsername(username);
        Seller seller = sellerRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No seller profile found for user: " + username));

        List<SellerInventory> inventories = inventoryRepository.findBySellerId(seller.getId());
        long totalProducts = inventories.size();
        long activeProducts = inventories.stream().filter(SellerInventory::isAvailable).count();
        long outOfStockProducts = inventories.stream()
                .filter(i -> i.isAvailable() && (i.getStockQuantity() - i.getReservedQuantity() <= 0))
                .count();

        List<Order> orders = orderRepository.findBySellerIdOrderByCreatedAtDesc(seller.getId());
        long totalOrders = orders.size();
        long pendingOrders = orders.stream()
                .filter(o -> o.getFulfillmentStatus() == OrderFulfillmentStatus.CREATED || o.getFulfillmentStatus() == OrderFulfillmentStatus.CONFIRMED)
                .count();
        long dispatchedOrders = orders.stream()
                .filter(o -> o.getFulfillmentStatus() == OrderFulfillmentStatus.DISPATCHED)
                .count();
        long completedOrders = orders.stream()
                .filter(o -> o.getFulfillmentStatus() == OrderFulfillmentStatus.DELIVERED)
                .count();
        long cancelledOrders = orders.stream()
                .filter(o -> o.getFulfillmentStatus() == OrderFulfillmentStatus.CANCELLED)
                .count();

        long totalRevenueInPaise = orders.stream()
                .filter(o -> o.getFulfillmentStatus() != OrderFulfillmentStatus.CANCELLED)
                .mapToLong(Order::getPaidAmountInPaise)
                .sum();

        List<CheckoutResponse> recentOrders = orders.stream()
                .limit(10)
                .map(this::mapOrderToSummary)
                .toList();

        SellerDashboardDTO dto = new SellerDashboardDTO();
        dto.setSellerId(seller.getId());
        dto.setBusinessName(seller.getBusinessName());
        dto.setTotalProducts(totalProducts);
        dto.setActiveProducts(activeProducts);
        dto.setOutOfStockProducts(outOfStockProducts);
        dto.setTotalOrders(totalOrders);
        dto.setPendingOrders(pendingOrders);
        dto.setDispatchedOrders(dispatchedOrders);
        dto.setCompletedOrders(completedOrders);
        dto.setCancelledOrders(cancelledOrders);
        dto.setTotalRevenueInPaise(totalRevenueInPaise);
        dto.setRecentOrders(recentOrders);
        return dto;
    }

    private CheckoutResponse mapOrderToSummary(Order order) {
        CheckoutResponse r = new CheckoutResponse();
        r.setOrderId(order.getId());
        r.setOrderNumber(order.getOrderNumber());
        r.setQuotationId(order.getQuotationId());
        r.setAcceptedRevisionNumber(order.getAcceptedRevisionNumber());
        r.setTotalAmountInPaise(order.getTotalAmountInPaise());
        r.setPaidAmountInPaise(order.getPaidAmountInPaise());
        r.setCurrency(order.getCurrency());
        r.setPaymentStatus(order.getPaymentStatus());
        r.setFulfillmentStatus(order.getFulfillmentStatus());
        r.setShippingAddress(order.getShippingAddress());
        r.setContactPhone(order.getContactPhone());
        r.setTrackingNumber(order.getTrackingNumber());
        r.setCancellationReason(order.getCancellationReason());
        r.setCreatedAt(order.getCreatedAt());
        return r;
    }

    @Override
    @Transactional
    public SellerProfileResponse updateSellerStatus(Long sellerId, boolean active, String adminUsername) {
        Seller seller = sellerRepository.findById(sellerId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile not found with ID: " + sellerId));

        seller.setActive(active);
        Seller updated = sellerRepository.save(seller);

        // Also sync application status
        if (!active && updated.getApplication() != null) {
            updated.getApplication().setApplicationStatus(ApplicationStatus.SUSPENDED);
            applicationRepository.save(updated.getApplication());

            // Deactivate seller category authorizations on suspension while preserving authorization records
            if (authorizationRepository != null) {
                List<SellerCategoryAuthorization> auths = authorizationRepository.findBySellerId(seller.getId());
                for (SellerCategoryAuthorization auth : auths) {
                    auth.setActive(false);
                    authorizationRepository.save(auth);
                }
                log.info("Suspended {} category authorizations for seller #{} ('{}')", auths.size(), sellerId, seller.getBusinessName());
            }
        } else if (active && updated.getApplication() != null && updated.getApplication().getApplicationStatus() == ApplicationStatus.SUSPENDED) {
            updated.getApplication().setApplicationStatus(ApplicationStatus.APPROVED);
            applicationRepository.save(updated.getApplication());

            // On reactivation: do not blindly reactivate; check license validity and previous authorizations
            if (authorizationRepository != null && licenseRepository != null) {
                List<SellerLicense> verifiedLicenses = licenseRepository.findBySellerId(seller.getId());
                List<SellerCategoryAuthorization> existingAuths = authorizationRepository.findBySellerId(seller.getId());
                for (SellerCategoryAuthorization auth : existingAuths) {
                    // Check if underlying statutory license is still legally unexpired
                    if (auth.getLicense() != null) {
                        if (auth.getLicense().getValidUntil() != null && !auth.getLicense().getValidUntil().isBefore(LocalDate.now())) {
                            auth.setActive(true);
                            authorizationRepository.save(auth);
                            log.info("Reactivated category authorization for seller #{} on category '{}'", sellerId, auth.getCategory().getCode());
                        } else {
                            log.warn("Category authorization for category '{}' remains inactive on seller #{} reactivation: license #{} expired on {}",
                                    auth.getCategory().getCode(), sellerId, auth.getLicense().getId(), auth.getLicense().getValidUntil());
                        }
                    } else if (!auth.getCategory().isRequiresStatutoryLicense()) {
                        auth.setActive(true);
                        authorizationRepository.save(auth);
                    }
                }
            }
        }

        if (auditLogRepository != null) {
            User admin = getUserByUsername(adminUsername);
            auditLogRepository.save(new AuditLog(admin, active ? "SELLER_STATUS_ACTIVATED" : "SELLER_STATUS_SUSPENDED",
                    "SELLER", sellerId, null, "Admin updated seller active status to " + active));
        }

        log.info("Seller profile #{} active status updated to {} by admin '{}'", sellerId, active, adminUsername);

        notificationService.sendNotification(
                seller.getUser(),
                active ? "SELLER_STATUS_CHANGED" : "SELLER_APP_SUSPENDED",
                active ? "Seller Account Reactivated" : "Seller Account Suspended",
                active ? "Your seller account has been reactivated with marketplace access." : "Your seller account has been suspended by an administrator.",
                "SELLER",
                sellerId
        );

        return SellerProfileResponse.fromEntity(updated);
    }

    private User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .or(() -> userRepository.findByEmail(username))
                .orElseThrow(() -> new ResourceNotFoundException("User not found with username: " + username));
    }

    private void syncSellerCategoryAuthorizations(Seller seller, List<SellerLicense> verifiedLicenses, List<String> explicitCategoryCodes) {
        if (categoryRepository == null || authorizationRepository == null) return;
        List<ProductCategory> allCategories = categoryRepository.findAll();
        for (ProductCategory cat : allCategories) {
            boolean shouldAuthorize = false;
            SellerLicense matchingLicense = null;

            if (explicitCategoryCodes != null && !explicitCategoryCodes.isEmpty()) {
                if (explicitCategoryCodes.stream().anyMatch(c -> c.equalsIgnoreCase(cat.getCode()) || c.equalsIgnoreCase(cat.getName()))) {
                    shouldAuthorize = true;
                    matchingLicense = findMatchingLicenseForCategory(cat, verifiedLicenses);
                }
            } else {
                if (!cat.isRequiresStatutoryLicense()) {
                    shouldAuthorize = true;
                } else {
                    matchingLicense = findMatchingLicenseForCategory(cat, verifiedLicenses);
                    if (matchingLicense != null) {
                        shouldAuthorize = true;
                    }
                }
            }

            if (shouldAuthorize) {
                if (!authorizationRepository.existsBySellerIdAndCategoryIdAndActiveTrue(seller.getId(), cat.getId())) {
                    SellerCategoryAuthorization auth = new SellerCategoryAuthorization(seller, cat, matchingLicense);
                    authorizationRepository.save(auth);
                    log.info("Category authorization granted for seller '{}' on category '{}'", seller.getBusinessName(), cat.getCode());
                }
            }
        }
    }

    private SellerLicense findMatchingLicenseForCategory(ProductCategory cat, List<SellerLicense> licenses) {
        for (SellerLicense lic : licenses) {
            if (lic.getValidUntil() != null && lic.getValidUntil().isBefore(java.time.LocalDate.now())) {
                continue; // expired
            }
            if ("PESTICIDES_FUNGICIDES".equalsIgnoreCase(cat.getCode()) && lic.getLicenseType() == LicenseType.PESTICIDE_RETAIL) {
                return lic;
            }
            if (("FERTILIZERS".equalsIgnoreCase(cat.getCode()) || "MICRONUTRIENTS".equalsIgnoreCase(cat.getCode()))
                    && lic.getLicenseType() == LicenseType.FERTILIZER_RETAIL) {
                return lic;
            }
            if ("SEEDS".equalsIgnoreCase(cat.getCode()) && lic.getLicenseType() == LicenseType.SEEDS_RETAIL) {
                return lic;
            }
            if (lic.getLicenseType() == LicenseType.GENERAL_AGRI_INPUTS) {
                return lic;
            }
        }
        return null;
    }
}
