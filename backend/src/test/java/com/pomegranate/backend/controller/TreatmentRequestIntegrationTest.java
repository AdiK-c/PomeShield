package com.pomegranate.backend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomegranate.backend.dto.marketplace.*;
import com.pomegranate.backend.dto.request.LoginRequest;
import com.pomegranate.backend.dto.request.RegisterRequest;
import com.pomegranate.backend.dto.response.AuthResponse;
import com.pomegranate.backend.entity.marketplace.ApplicationStatus;
import com.pomegranate.backend.entity.marketplace.FulfillmentMode;
import com.pomegranate.backend.entity.marketplace.LicenseType;
import com.pomegranate.backend.entity.marketplace.ProductCategory;
import com.pomegranate.backend.entity.marketplace.SellerMatchStatus;
import com.pomegranate.backend.entity.marketplace.TreatmentRequestStatus;
import com.pomegranate.backend.entity.marketplace.UrgencyLevel;
import com.pomegranate.backend.repository.marketplace.ProductCategoryRepository;
import com.pomegranate.backend.repository.marketplace.TreatmentRequestSellerMatchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TreatmentRequestIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductCategoryRepository categoryRepository;

    @Autowired
    private TreatmentRequestSellerMatchRepository matchRepository;

    @Autowired
    private com.pomegranate.backend.repository.ScanRepository scanRepository;

    @Autowired
    private com.pomegranate.backend.repository.UserRepository userRepository;

    @Autowired
    private com.pomegranate.backend.repository.marketplace.SellerRepository sellerRepository;

    @Autowired
    private com.pomegranate.backend.repository.marketplace.SellerCategoryAuthorizationRepository sellerCategoryAuthRepository;

    @Autowired
    private com.pomegranate.backend.repository.marketplace.SellerLicenseRepository sellerLicenseRepository;

    private String adminToken;
    private String farmer1Token;
    private String farmer2Token;
    private String seller1Token; // Holds PESTICIDE_RETAIL license
    private String seller2Token; // Holds FERTILIZER_RETAIL license

    private Long pesticideCatId;
    private Long fertilizerCatId;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = obtainAccessToken("admin_system", "Pomegranate@2026");
        farmer1Token = obtainAccessToken("farmer_ramesh", "Pomegranate@2026");

        // Register and login Farmer 2
        registerUser("farmer2_suresh", "farmer2@example.com", "Suresh Patil", "+919822114455");
        farmer2Token = obtainAccessToken("farmer2_suresh", "Pomegranate@2026");

        // Resolve categories
        pesticideCatId = categoryRepository.findByCodeIgnoreCase("PESTICIDES_FUNGICIDES")
                .map(ProductCategory::getId).orElseThrow();
        fertilizerCatId = categoryRepository.findByCodeIgnoreCase("FERTILIZERS")
                .map(ProductCategory::getId).orElseThrow();

        // Onboard Seller 1 (holds PESTICIDE_RETAIL license)
        seller1Token = onboardSeller("seller1_krishi", "TL-MAH-P4-001", LicenseType.PESTICIDE_RETAIL, "LIC-PEST-P4-001");

        // Onboard Seller 2 (holds FERTILIZER_RETAIL license)
        seller2Token = onboardSeller("seller2_agro", "TL-MAH-P4-002", LicenseType.FERTILIZER_RETAIL, "LIC-FERT-P4-002");
    }

    private String obtainAccessToken(String username, String password) throws Exception {
        LoginRequest req = new LoginRequest(username, password);
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();
        AuthResponse auth = objectMapper.readValue(res.getResponse().getContentAsString(), AuthResponse.class);
        return auth.getToken();
    }

    private void registerUser(String username, String email, String fullName, String phone) throws Exception {
        RegisterRequest regReq = new RegisterRequest();
        regReq.setUsername(username);
        regReq.setEmail(email);
        regReq.setPassword("Pomegranate@2026");
        regReq.setFullName(fullName);
        regReq.setPhoneNumber(phone);
        regReq.setPreferredLanguage("en");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regReq)))
                .andExpect(status().isCreated());
    }

    private String onboardSeller(String username, String tradeLicense, LicenseType licenseType, String licenseNumber) throws Exception {
        registerUser(username, username + "@example.com", "Business " + username, "+919811" + (System.nanoTime() % 1000000));
        String userToken = obtainAccessToken(username, "Pomegranate@2026");

        SellerApplicationRequest appReq = new SellerApplicationRequest();
        appReq.setBusinessName("Store " + username);
        appReq.setTradeLicenseNumber(tradeLicense);
        appReq.setGstin("27AAAAA0000A1Z5");
        appReq.setStoreAddress("Shop 10, Agri Market, Solapur");
        appReq.setDistrict("Solapur");
        appReq.setTaluka("Pandharpur");
        appReq.setPincode("413304");
        appReq.setLatitude(17.6778);
        appReq.setLongitude(75.3283);
        appReq.setSupportsDelivery(true);
        appReq.setDeliveryRadiusKm(30.0);

        MvcResult appRes = mockMvc.perform(post("/api/v1/sellers/apply")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(appReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Long appId = objectMapper.readTree(appRes.getResponse().getContentAsString()).get("id").asLong();

        MockMultipartFile mockFile = new MockMultipartFile(
                "file", "license.pdf", "application/pdf", "%PDF-1.4 test license".getBytes()
        );
        mockMvc.perform(multipart("/api/v1/sellers/applications/" + appId + "/licenses")
                        .file(mockFile)
                        .header("Authorization", "Bearer " + userToken)
                        .param("licenseType", licenseType.name())
                        .param("licenseNumber", licenseNumber)
                        .param("issuingAuthority", "DAO Solapur")
                        .param("validFrom", LocalDate.now().toString())
                        .param("validUntil", LocalDate.now().plusYears(3).toString()))
                .andExpect(status().isCreated());

        AdminReviewRequest reviewReq = new AdminReviewRequest();
        reviewReq.setDecision(ApplicationStatus.APPROVED);
        reviewReq.setAdminNotes("Approved for integration test");

        mockMvc.perform(patch("/api/v1/admin/seller-applications/" + appId + "/review")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reviewReq)))
                .andExpect(status().isOk());

        return obtainAccessToken(username, "Pomegranate@2026");
    }

    private Long createTreatmentRequestHelper(String token, Long categoryId, String district, String taluka) throws Exception {
        TreatmentRequestCreateRequest req = new TreatmentRequestCreateRequest();
        req.setRequiredCategoryId(categoryId);
        req.setCropStage("FRUIT_SET");
        req.setOrchardAreaAcres(3.5);
        req.setTargetDiseaseKey("bacterial_blight");
        req.setProblemDescription("Severe oily dark lesions observed on 30% of fruits");
        req.setQuantityNeeded("2 kg");
        req.setPreferredFulfillmentMode(FulfillmentMode.ANY);
        req.setDeliveryDistrict(district);
        req.setDeliveryTaluka(taluka);
        req.setDeliveryPincode("413304");
        req.setUrgencyLevel(UrgencyLevel.HIGH);

        MvcResult res = mockMvc.perform(post("/api/v1/treatment-requests")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("MATCHING"))
                .andReturn();

        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    @DisplayName("Farmer creates treatment request: server matches eligible sellers, but ZERO data disclosed before consent")
    void testFarmerCreatesTreatmentRequest_ZeroSellerDisclosureBeforeConsent() throws Exception {
        Long requestId = createTreatmentRequestHelper(farmer1Token, pesticideCatId, "Solapur", "Pandharpur");

        // Farmer can view own request and matched sellers
        mockMvc.perform(get("/api/v1/treatment-requests/" + requestId)
                        .header("Authorization", "Bearer " + farmer1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(requestId))
                .andExpect(jsonPath("$.status").value("MATCHING"))
                .andExpect(jsonPath("$.matchedSellersCount").value(greaterThanOrEqualTo(1)));

        // Matched seller (seller1_krishi) cannot see request in inbox before consent is granted
        mockMvc.perform(get("/api/v1/seller/requests")
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));

        // Matched seller attempting to directly access request detail before consent receives 403 Forbidden
        mockMvc.perform(get("/api/v1/seller/requests/" + requestId)
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("Active farmer consent is required")));
    }

    @Test
    @DisplayName("Granular consent grant: Seller can view request, and data is strictly filtered based on consent flags")
    void testFarmerGrantsConsent_SellerViewsFilteredDetails() throws Exception {
        Long requestId = createTreatmentRequestHelper(farmer1Token, pesticideCatId, "Solapur", "Pandharpur");

        // Farmer grants consent with specific disclosure flags
        FarmerConsentGrantRequest consentReq = new FarmerConsentGrantRequest();
        consentReq.setPurpose("Bacterial blight quotation");
        consentReq.setShareProblemDescription(true);
        consentReq.setShareLocation(true);
        consentReq.setSharePhoneNumber(true);
        consentReq.setShareExactAddress(false);
        consentReq.setShareDiagnosisSummary(false); // Do not disclose diagnosis
        consentReq.setValidityDays(10);

        mockMvc.perform(post("/api/v1/treatment-requests/" + requestId + "/consent")
                        .header("Authorization", "Bearer " + farmer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(consentReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONSENT_GRANTED"))
                .andExpect(jsonPath("$.activeConsent.status").value("ACTIVE"))
                .andExpect(jsonPath("$.activeConsent.sharePhoneNumber").value(true));

        // Seller 1 now sees the request in seller inbox
        mockMvc.perform(get("/api/v1/seller/requests")
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.content[0].treatmentRequestId").value(requestId));

        // Seller 1 fetches request details: phone is disclosed, but diagnosis is redacted
        mockMvc.perform(get("/api/v1/seller/requests/" + requestId)
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.treatmentRequestId").value(requestId))
                .andExpect(jsonPath("$.problemDescription").value("Severe oily dark lesions observed on 30% of fruits"))
                .andExpect(jsonPath("$.deliveryDistrict").value("Solapur"))
                .andExpect(jsonPath("$.farmerPhoneNumber").isNotEmpty())
                .andExpect(jsonPath("$.diagnosisDisease").doesNotExist());
    }

    @Test
    @DisplayName("Revoked consent immediately blocks subsequent seller access (403 Forbidden)")
    void testFarmerRevokesConsent_BlocksSubsequentSellerAccess() throws Exception {
        Long requestId = createTreatmentRequestHelper(farmer1Token, pesticideCatId, "Solapur", "Pandharpur");

        // Grant consent
        FarmerConsentGrantRequest consentReq = new FarmerConsentGrantRequest();
        mockMvc.perform(post("/api/v1/treatment-requests/" + requestId + "/consent")
                        .header("Authorization", "Bearer " + farmer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(consentReq)))
                .andExpect(status().isOk());

        // Verify seller has access
        mockMvc.perform(get("/api/v1/seller/requests/" + requestId)
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isOk());

        // Farmer revokes consent
        FarmerConsentRevokeRequest revokeReq = new FarmerConsentRevokeRequest("Found alternate local solution");
        mockMvc.perform(post("/api/v1/treatment-requests/" + requestId + "/consent/revoke")
                        .header("Authorization", "Bearer " + farmer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(revokeReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Seller's access is immediately revoked
        mockMvc.perform(get("/api/v1/seller/requests/" + requestId)
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("Active farmer consent is required")));

        // Seller inbox no longer lists the revoked request
        mockMvc.perform(get("/api/v1/seller/requests")
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    @DisplayName("IDOR defense: Farmer A cannot access Farmer B's treatment request (403)")
    void testIdorDefenseFarmerCannotAccessOthersRequest() throws Exception {
        Long farmer1RequestId = createTreatmentRequestHelper(farmer1Token, pesticideCatId, "Solapur", "Pandharpur");

        // Farmer 2 attempts to fetch Farmer 1's request
        mockMvc.perform(get("/api/v1/treatment-requests/" + farmer1RequestId)
                        .header("Authorization", "Bearer " + farmer2Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("You do not own this treatment request")));

        // Farmer 2 attempts to grant consent on Farmer 1's request
        FarmerConsentGrantRequest consentReq = new FarmerConsentGrantRequest();
        mockMvc.perform(post("/api/v1/treatment-requests/" + farmer1RequestId + "/consent")
                        .header("Authorization", "Bearer " + farmer2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(consentReq)))
                .andExpect(status().isForbidden());

        // Farmer 2 attempts to revoke consent on Farmer 1's request
        mockMvc.perform(post("/api/v1/treatment-requests/" + farmer1RequestId + "/consent/revoke")
                        .header("Authorization", "Bearer " + farmer2Token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Category authorization gating: Unmatched seller cannot access request (403)")
    void testUnmatchedSellerCannotAccessRequest() throws Exception {
        // Request requires PESTICIDES_FUNGICIDES category
        Long requestId = createTreatmentRequestHelper(farmer1Token, pesticideCatId, "Solapur", "Pandharpur");

        FarmerConsentGrantRequest consentReq = new FarmerConsentGrantRequest();
        mockMvc.perform(post("/api/v1/treatment-requests/" + requestId + "/consent")
                        .header("Authorization", "Bearer " + farmer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(consentReq)))
                .andExpect(status().isOk());

        // Seller 2 (only licensed for FERTILIZERS) was not matched to this pesticide request
        mockMvc.perform(get("/api/v1/seller/requests/" + requestId)
                        .header("Authorization", "Bearer " + seller2Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("You have not been matched to this treatment request")));
    }

    @Test
    @DisplayName("Seller can express interest or decline matched request")
    void testSellerCanRespondToRequest() throws Exception {
        Long requestId = createTreatmentRequestHelper(farmer1Token, pesticideCatId, "Solapur", "Pandharpur");

        FarmerConsentGrantRequest consentReq = new FarmerConsentGrantRequest();
        mockMvc.perform(post("/api/v1/treatment-requests/" + requestId + "/consent")
                        .header("Authorization", "Bearer " + farmer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(consentReq)))
                .andExpect(status().isOk());

        // Seller responds INTERESTED
        SellerRespondMatchRequest respondReq = new SellerRespondMatchRequest(
                SellerMatchStatus.INTERESTED,
                "We have fresh stock of Streptocycline and Copper Oxychloride available for immediate dispatch."
        );

        mockMvc.perform(post("/api/v1/seller/requests/" + requestId + "/respond")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(respondReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchStatus").value("INTERESTED"))
                .andExpect(jsonPath("$.sellerResponseNotes").value(containsString("fresh stock of Streptocycline")));

        // Farmer checks matched sellers and sees Seller 1 is INTERESTED
        mockMvc.perform(get("/api/v1/treatment-requests/" + requestId + "/matches")
                        .header("Authorization", "Bearer " + farmer1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].matchStatus").value("INTERESTED"));
    }

    @Test
    @DisplayName("Admin can inspect treatment requests and full consent audit history")
    void testAdminCanInspectRequestsAndConsentHistory() throws Exception {
        Long requestId = createTreatmentRequestHelper(farmer1Token, pesticideCatId, "Solapur", "Pandharpur");

        // Grant consent twice to create history
        FarmerConsentGrantRequest grant1 = new FarmerConsentGrantRequest();
        grant1.setPurpose("Initial quote");
        mockMvc.perform(post("/api/v1/treatment-requests/" + requestId + "/consent")
                        .header("Authorization", "Bearer " + farmer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(grant1)))
                .andExpect(status().isOk());

        FarmerConsentGrantRequest grant2 = new FarmerConsentGrantRequest();
        grant2.setPurpose("Updated scope quote");
        grant2.setSharePhoneNumber(true);
        mockMvc.perform(post("/api/v1/treatment-requests/" + requestId + "/consent")
                        .header("Authorization", "Bearer " + farmer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(grant2)))
                .andExpect(status().isOk());

        // Admin lists all requests
        mockMvc.perform(get("/api/v1/admin/treatment-requests")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))));

        // Admin inspects consent audit history for this request
        mockMvc.perform(get("/api/v1/admin/treatment-requests/" + requestId + "/consents")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$[1].status").value("REVOKED"))
                .andExpect(jsonPath("$[1].revocationReason").value("Superseded by new consent grant"));
    }

    @Test
    @DisplayName("IDOR defense: Farmer cannot reference another farmer's diagnostic scan (403)")
    void testFarmerCannotReferenceAnotherUsersScan() throws Exception {
        // Farmer 1 owns a diagnostic scan
        com.pomegranate.backend.entity.User farmer1 = userRepository.findByUsername("farmer_ramesh").orElseThrow();
        com.pomegranate.backend.entity.Scan scan = new com.pomegranate.backend.entity.Scan(farmer1, "/uploads/scans/test.jpg", "FRUIT", "Plot-A", 17.67, 75.32);
        scan = scanRepository.save(scan);
        Long scanId = scan.getId();

        // Farmer 2 attempts to create a treatment request referencing Farmer 1's scan
        TreatmentRequestCreateRequest req = new TreatmentRequestCreateRequest();
        req.setRequiredCategoryId(pesticideCatId);
        req.setOriginatingScanId(scanId); // Farmer 1's scan!
        req.setProblemDescription("Bacterial Blight issue");
        req.setDeliveryDistrict("Solapur");
        req.setDeliveryTaluka("Pandharpur");
        req.setDeliveryPincode("413304");

        mockMvc.perform(post("/api/v1/treatment-requests")
                        .header("Authorization", "Bearer " + farmer2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("You do not own the specified diagnostic scan")));
    }

    @Test
    @DisplayName("Suspended seller cannot access treatment requests (403)")
    void testSuspendedSellerCannotAccessRequests() throws Exception {
        Long requestId = createTreatmentRequestHelper(farmer1Token, pesticideCatId, "Solapur", "Pandharpur");

        // Grant consent so request is open to Seller 1
        FarmerConsentGrantRequest consentReq = new FarmerConsentGrantRequest();
        mockMvc.perform(post("/api/v1/treatment-requests/" + requestId + "/consent")
                        .header("Authorization", "Bearer " + farmer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(consentReq)))
                .andExpect(status().isOk());

        // Verify Seller 1 has access initially
        mockMvc.perform(get("/api/v1/seller/requests/" + requestId)
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isOk());

        // Get Seller 1 profile ID
        MvcResult profileRes = mockMvc.perform(get("/api/v1/seller/profile")
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isOk())
                .andReturn();
        Long seller1Id = objectMapper.readTree(profileRes.getResponse().getContentAsString()).get("id").asLong();

        // Admin suspends Seller 1
        UpdateSellerStatusRequest suspendReq = new UpdateSellerStatusRequest();
        suspendReq.setActive(false);
        suspendReq.setReason("Regulatory compliance review pending");

        mockMvc.perform(patch("/api/v1/admin/sellers/" + seller1Id + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(suspendReq)))
                .andExpect(status().isOk());

        // Suspended seller attempting to access request receives 403 Forbidden
        mockMvc.perform(get("/api/v1/seller/requests/" + requestId)
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Selective consent: Excluded seller receives 403 on detail and respond; selected seller succeeds")
    void testSelectiveConsent_ExcludedSellerReceives403_SelectedSellerSucceeds() throws Exception {
        // Onboard Seller 3 who also qualifies for PESTICIDES in Solapur
        String seller3Token = onboardSeller("seller3_pest", "TL-MAH-P4-003", LicenseType.PESTICIDE_RETAIL, "LIC-PEST-P4-003");

        Long requestId = createTreatmentRequestHelper(farmer1Token, pesticideCatId, "Solapur", "Pandharpur");

        // Obtain seller IDs
        MvcResult p1Res = mockMvc.perform(get("/api/v1/seller/profile").header("Authorization", "Bearer " + seller1Token)).andReturn();
        Long seller1Id = objectMapper.readTree(p1Res.getResponse().getContentAsString()).get("id").asLong();

        MvcResult p3Res = mockMvc.perform(get("/api/v1/seller/profile").header("Authorization", "Bearer " + seller3Token)).andReturn();
        Long seller3Id = objectMapper.readTree(p3Res.getResponse().getContentAsString()).get("id").asLong();

        // Farmer grants consent specifically to Seller 1 only (excluding Seller 3)
        FarmerConsentGrantRequest consentReq = new FarmerConsentGrantRequest();
        consentReq.setSelectedSellerIds(List.of(seller1Id));
        mockMvc.perform(post("/api/v1/treatment-requests/" + requestId + "/consent")
                        .header("Authorization", "Bearer " + farmer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(consentReq)))
                .andExpect(status().isOk());

        // 1. Excluded seller receives 403 on detail retrieval
        mockMvc.perform(get("/api/v1/seller/requests/" + requestId)
                        .header("Authorization", "Bearer " + seller3Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("You are excluded or have declined this treatment request")));

        // 2. Excluded seller receives 403 on respond
        SellerRespondMatchRequest respondReq = new SellerRespondMatchRequest(SellerMatchStatus.INTERESTED, "Can offer competitive quote");
        mockMvc.perform(post("/api/v1/seller/requests/" + requestId + "/respond")
                        .header("Authorization", "Bearer " + seller3Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(respondReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("You are excluded or have declined this treatment request")));

        // 8. Selected seller retains legitimate access and responds successfully
        mockMvc.perform(get("/api/v1/seller/requests/" + requestId)
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/seller/requests/" + requestId + "/respond")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(respondReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchStatus").value("INTERESTED"));
    }

    @Test
    @DisplayName("Revoked category authorization after matching blocks detail access and respond")
    void testCategoryAuthorizationRevokedAfterMatching_BlocksAccess() throws Exception {
        Long requestId = createTreatmentRequestHelper(farmer1Token, pesticideCatId, "Solapur", "Pandharpur");

        FarmerConsentGrantRequest consentReq = new FarmerConsentGrantRequest();
        mockMvc.perform(post("/api/v1/treatment-requests/" + requestId + "/consent")
                        .header("Authorization", "Bearer " + farmer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(consentReq)))
                .andExpect(status().isOk());

        // Verify initial access
        mockMvc.perform(get("/api/v1/seller/requests/" + requestId)
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isOk());

        MvcResult pRes = mockMvc.perform(get("/api/v1/seller/profile").header("Authorization", "Bearer " + seller1Token)).andReturn();
        Long seller1Id = objectMapper.readTree(pRes.getResponse().getContentAsString()).get("id").asLong();

        // Deactivate category authorization dynamically
        com.pomegranate.backend.entity.marketplace.SellerCategoryAuthorization auth = sellerCategoryAuthRepository
                .findBySellerIdAndCategoryIdAndActiveTrue(seller1Id, pesticideCatId).orElseThrow();
        auth.setActive(false);
        sellerCategoryAuthRepository.save(auth);

        // Access detail -> 403 Forbidden
        mockMvc.perform(get("/api/v1/seller/requests/" + requestId)
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("category authorization is not active")));

        // Respond -> 403 Forbidden
        SellerRespondMatchRequest respondReq = new SellerRespondMatchRequest(SellerMatchStatus.INTERESTED, "Test notes");
        mockMvc.perform(post("/api/v1/seller/requests/" + requestId + "/respond")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(respondReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("category authorization is not active")));
    }

    @Test
    @DisplayName("Statutory license expiring after matching blocks request details and response submission")
    void testStatutoryLicenseExpiresAfterMatching_BlocksDetailAndRespond() throws Exception {
        Long requestId = createTreatmentRequestHelper(farmer1Token, pesticideCatId, "Solapur", "Pandharpur");

        FarmerConsentGrantRequest consentReq = new FarmerConsentGrantRequest();
        mockMvc.perform(post("/api/v1/treatment-requests/" + requestId + "/consent")
                        .header("Authorization", "Bearer " + farmer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(consentReq)))
                .andExpect(status().isOk());

        // Verify initial access
        mockMvc.perform(get("/api/v1/seller/requests/" + requestId)
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isOk());

        MvcResult pRes = mockMvc.perform(get("/api/v1/seller/profile").header("Authorization", "Bearer " + seller1Token)).andReturn();
        Long seller1Id = objectMapper.readTree(pRes.getResponse().getContentAsString()).get("id").asLong();

        // Expire statutory license
        List<com.pomegranate.backend.entity.marketplace.SellerLicense> licenses = sellerLicenseRepository.findBySellerId(seller1Id);
        assertThat(licenses).isNotEmpty();
        com.pomegranate.backend.entity.marketplace.SellerLicense license = licenses.get(0);
        license.setValidUntil(LocalDate.now().minusDays(1));
        sellerLicenseRepository.save(license);

        // Detail access -> 403 Forbidden
        mockMvc.perform(get("/api/v1/seller/requests/" + requestId)
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("Statutory license for this product category has expired")));

        // Respond -> 403 Forbidden
        SellerRespondMatchRequest respondReq = new SellerRespondMatchRequest(SellerMatchStatus.INTERESTED, "Attempt response with expired license");
        mockMvc.perform(post("/api/v1/seller/requests/" + requestId + "/respond")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(respondReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("Statutory license for this product category has expired")));
    }

    @Test
    @DisplayName("Seller cannot respond after farmer consent is revoked (403)")
    void testSellerCannotRespondAfterConsentRevocation() throws Exception {
        Long requestId = createTreatmentRequestHelper(farmer1Token, pesticideCatId, "Solapur", "Pandharpur");

        FarmerConsentGrantRequest consentReq = new FarmerConsentGrantRequest();
        mockMvc.perform(post("/api/v1/treatment-requests/" + requestId + "/consent")
                        .header("Authorization", "Bearer " + farmer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(consentReq)))
                .andExpect(status().isOk());

        // Farmer revokes consent
        FarmerConsentRevokeRequest revokeReq = new FarmerConsentRevokeRequest("No longer required");
        mockMvc.perform(post("/api/v1/treatment-requests/" + requestId + "/consent/revoke")
                        .header("Authorization", "Bearer " + farmer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(revokeReq)))
                .andExpect(status().isOk());

        // Seller attempts to respond -> 403 Forbidden
        SellerRespondMatchRequest respondReq = new SellerRespondMatchRequest(SellerMatchStatus.INTERESTED, "Response after revocation");
        mockMvc.perform(post("/api/v1/seller/requests/" + requestId + "/respond")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(respondReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("Active farmer consent is required")));
    }
}
