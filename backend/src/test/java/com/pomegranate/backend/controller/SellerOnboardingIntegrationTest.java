package com.pomegranate.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomegranate.backend.dto.marketplace.AdminReviewRequest;
import com.pomegranate.backend.dto.marketplace.SellerApplicationRequest;
import com.pomegranate.backend.dto.request.LoginRequest;
import com.pomegranate.backend.dto.response.AuthResponse;
import com.pomegranate.backend.entity.marketplace.ApplicationStatus;
import com.pomegranate.backend.entity.marketplace.LicenseType;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SellerOnboardingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String farmerToken;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        farmerToken = obtainAccessToken("farmer_ramesh", "Pomegranate@2026");
        adminToken = obtainAccessToken("admin_system", "Pomegranate@2026");
    }

    private String obtainAccessToken(String username, String password) throws Exception {
        LoginRequest loginReq = new LoginRequest(username, password);
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andReturn();

        AuthResponse auth = objectMapper.readValue(result.getResponse().getContentAsString(), AuthResponse.class);
        return auth.getToken();
    }

    private SellerApplicationRequest createSampleRequest(String licenseSuffix) {
        SellerApplicationRequest req = new SellerApplicationRequest();
        req.setBusinessName("Solapur Krishi Seva Kendra " + licenseSuffix);
        req.setTradeLicenseNumber("TL-MAH-2026-" + licenseSuffix);
        req.setGstin("27AAAAA0000A1Z5");
        req.setStoreAddress("Shop 4, Market Yard, Pandharpur Road");
        req.setDistrict("Solapur");
        req.setTaluka("Pandharpur");
        req.setPincode("413304");
        req.setLatitude(17.6778);
        req.setLongitude(75.3283);
        req.setSupportsDelivery(true);
        req.setDeliveryRadiusKm(30.0);
        return req;
    }

    @Test
    @DisplayName("Farmer should successfully submit unprivileged seller application with status SUBMITTED")
    void testSubmitApplicationSuccess() throws Exception {
        SellerApplicationRequest req = createSampleRequest("001");

        mockMvc.perform(post("/api/v1/sellers/apply")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.applicationStatus").value("SUBMITTED"))
                .andExpect(jsonPath("$.businessName").value("Solapur Krishi Seva Kendra 001"))
                .andExpect(jsonPath("$.tradeLicenseNumber").value("TL-MAH-2026-001"))
                .andExpect(jsonPath("$.applicantUsername").value("farmer_ramesh"));
    }

    @Test
    @DisplayName("Applicant should NOT receive ROLE_SELLER on submission; access to /seller/profile must be forbidden")
    void testApplicantDoesNotGetSellerRoleOnSubmission() throws Exception {
        SellerApplicationRequest req = createSampleRequest("002");

        mockMvc.perform(post("/api/v1/sellers/apply")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        // Attempting to access seller profile with farmer token must return 403 Forbidden
        mockMvc.perform(get("/api/v1/seller/profile")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Applicant should not be allowed to submit duplicate application while one is pending")
    void testPreventDuplicatePendingApplication() throws Exception {
        SellerApplicationRequest req1 = createSampleRequest("003");
        SellerApplicationRequest req2 = createSampleRequest("004");

        mockMvc.perform(post("/api/v1/sellers/apply")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req1)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/sellers/apply")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req2)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A seller application is already pending review for this user account"));
    }

    @Test
    @DisplayName("Applicant can upload statutory retail license document (PDF/JPG) to their application")
    void testUploadLicenseSuccess() throws Exception {
        SellerApplicationRequest req = createSampleRequest("005");
        MvcResult appResult = mockMvc.perform(post("/api/v1/sellers/apply")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        Long appId = objectMapper.readTree(appResult.getResponse().getContentAsString()).get("id").asLong();

        MockMultipartFile mockFile = new MockMultipartFile(
                "file",
                "pesticide_license.pdf",
                "application/pdf",
                "%PDF-1.4 sample license document content".getBytes()
        );

        mockMvc.perform(multipart("/api/v1/sellers/applications/" + appId + "/licenses")
                        .file(mockFile)
                        .header("Authorization", "Bearer " + farmerToken)
                        .param("licenseType", "PESTICIDE_RETAIL")
                        .param("licenseNumber", "LIC-PUN-PEST-8921")
                        .param("issuingAuthority", "District Agricultural Officer, Solapur")
                        .param("validFrom", LocalDate.now().toString())
                        .param("validUntil", LocalDate.now().plusYears(3).toString()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.licenseType").value("PESTICIDE_RETAIL"))
                .andExpect(jsonPath("$.licenseNumber").value("LIC-PUN-PEST-8921"))
                .andExpect(jsonPath("$.verified").value(false));
    }

    @Test
    @DisplayName("Non-applicant cannot upload license to another user's application (Ownership guard)")
    void testNonApplicantCannotUploadLicense() throws Exception {
        SellerApplicationRequest req = createSampleRequest("006");
        MvcResult appResult = mockMvc.perform(post("/api/v1/sellers/apply")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        Long appId = objectMapper.readTree(appResult.getResponse().getContentAsString()).get("id").asLong();

        // Obtain token for a different farmer (expert user acting as non-applicant)
        String expertToken = obtainAccessToken("expert_sharma", "Pomegranate@2026");

        MockMultipartFile mockFile = new MockMultipartFile(
                "file", "license.pdf", "application/pdf", "%PDF-1.4 test".getBytes()
        );

        mockMvc.perform(multipart("/api/v1/sellers/applications/" + appId + "/licenses")
                        .file(mockFile)
                        .header("Authorization", "Bearer " + expertToken)
                        .param("licenseType", "PESTICIDE_RETAIL")
                        .param("licenseNumber", "LIC-PUN-999")
                        .param("issuingAuthority", "DAO")
                        .param("validFrom", LocalDate.now().toString())
                        .param("validUntil", LocalDate.now().plusYears(1).toString()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Non-admin user cannot access admin review endpoints")
    void testNonAdminCannotAccessAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/v1/admin/seller-applications")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Full Lifecycle: Application submission, license upload, admin approval, dynamic ROLE_SELLER, and prompt suspension")
    void testFullSellerLifecycleAndDynamicAuthorities() throws Exception {
        // 1. Submit application
        SellerApplicationRequest req = createSampleRequest("007");
        MvcResult appResult = mockMvc.perform(post("/api/v1/sellers/apply")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        Long appId = objectMapper.readTree(appResult.getResponse().getContentAsString()).get("id").asLong();

        // 2. Upload license
        MockMultipartFile mockFile = new MockMultipartFile(
                "file", "license.pdf", "application/pdf", "%PDF-1.4 sample".getBytes()
        );
        mockMvc.perform(multipart("/api/v1/sellers/applications/" + appId + "/licenses")
                        .file(mockFile)
                        .header("Authorization", "Bearer " + farmerToken)
                        .param("licenseType", "FERTILIZER_RETAIL")
                        .param("licenseNumber", "FERT-SOL-2026-101")
                        .param("issuingAuthority", "Department of Agriculture Maharashtra")
                        .param("validFrom", LocalDate.now().toString())
                        .param("validUntil", LocalDate.now().plusYears(2).toString()))
                .andExpect(status().isCreated());

        // 3. Admin lists and reviews application
        mockMvc.perform(get("/api/v1/admin/seller-applications")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("status", "SUBMITTED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        // 4. Admin approves application
        AdminReviewRequest reviewReq = new AdminReviewRequest();
        reviewReq.setDecision(ApplicationStatus.APPROVED);
        reviewReq.setAdminNotes("Physical shop inspected; statutory fertilizer license validated.");

        mockMvc.perform(patch("/api/v1/admin/seller-applications/" + appId + "/review")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reviewReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationStatus").value("APPROVED"));

        // 5. Approved seller now has dynamic ROLE_SELLER: access to /seller/profile must SUCCEED
        MvcResult profileResult = mockMvc.perform(get("/api/v1/seller/profile")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.businessName").value("Solapur Krishi Seva Kendra 007"))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();

        Long sellerId = objectMapper.readTree(profileResult.getResponse().getContentAsString()).get("id").asLong();

        // 6. Farmer capabilities remain intact: access to /api/v1/scans must SUCCEED
        mockMvc.perform(get("/api/v1/scans")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk());

        // 7. Admin suspends seller account
        AdminReviewRequest suspendReq = new AdminReviewRequest();
        suspendReq.setDecision(ApplicationStatus.SUSPENDED);
        suspendReq.setAdminNotes("Temporary suspension due to periodic audit.");

        mockMvc.perform(patch("/api/v1/admin/seller-applications/" + appId + "/review")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(suspendReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationStatus").value("SUSPENDED"));

        // 8. PROMPT REVOCATION: on next request with SAME token, seller access must IMMEDIATELY fail with 403 Forbidden
        mockMvc.perform(get("/api/v1/seller/profile")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());

        // 9. But personal farmer capabilities STILL remain intact after suspension!
        mockMvc.perform(get("/api/v1/scans")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Admin can reject a seller application")
    void testAdminCanRejectApplication() throws Exception {
        SellerApplicationRequest req = createSampleRequest("008");
        MvcResult appResult = mockMvc.perform(post("/api/v1/sellers/apply")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        Long appId = objectMapper.readTree(appResult.getResponse().getContentAsString()).get("id").asLong();

        AdminReviewRequest rejectReq = new AdminReviewRequest();
        rejectReq.setDecision(ApplicationStatus.REJECTED);
        rejectReq.setAdminNotes("Invalid trade license document submitted.");

        mockMvc.perform(patch("/api/v1/admin/seller-applications/" + appId + "/review")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rejectReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationStatus").value("REJECTED"));

        // Verify no active seller profile was created
        mockMvc.perform(get("/api/v1/seller/profile")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Validation should reject application with invalid Indian pincode")
    void testValidationRejectsInvalidPincode() throws Exception {
        SellerApplicationRequest req = createSampleRequest("009");
        req.setPincode("01234"); // Invalid: not 6 digits, starts with 0

        mockMvc.perform(post("/api/v1/sellers/apply")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed for request payload"))
                .andExpect(jsonPath("$.details[0]").value(org.hamcrest.Matchers.containsString("pincode: Pincode must be a valid 6-digit Indian postal code")));
    }
}
