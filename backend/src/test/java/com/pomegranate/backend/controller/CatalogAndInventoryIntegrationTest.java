package com.pomegranate.backend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomegranate.backend.dto.marketplace.AdminReviewRequest;
import com.pomegranate.backend.dto.marketplace.InventoryStockUpdateRequest;
import com.pomegranate.backend.dto.marketplace.ProductCreateRequest;
import com.pomegranate.backend.dto.marketplace.ProductLabelInstructionDto;
import com.pomegranate.backend.dto.marketplace.ProductUpdateRequest;
import com.pomegranate.backend.dto.marketplace.SellerApplicationRequest;
import com.pomegranate.backend.dto.marketplace.SellerInventoryItemRequest;
import com.pomegranate.backend.dto.marketplace.UpdateSellerStatusRequest;
import com.pomegranate.backend.dto.request.LoginRequest;
import com.pomegranate.backend.dto.request.RegisterRequest;
import com.pomegranate.backend.dto.response.AuthResponse;
import com.pomegranate.backend.entity.marketplace.ApplicationStatus;
import com.pomegranate.backend.entity.marketplace.LicenseType;
import com.pomegranate.backend.entity.marketplace.ProductCategory;
import com.pomegranate.backend.entity.marketplace.ToxicityBand;
import com.pomegranate.backend.repository.marketplace.ProductCategoryRepository;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CatalogAndInventoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductCategoryRepository categoryRepository;

    private String adminToken;
    private String farmerToken;
    private String seller1Token;
    private String seller2Token;

    private Long pesticideCatId;
    private Long fertilizerCatId;
    private Long bioStimulantCatId;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = obtainAccessToken("admin_system", "Pomegranate@2026");
        farmerToken = obtainAccessToken("farmer_ramesh", "Pomegranate@2026");

        // Resolve categories
        pesticideCatId = categoryRepository.findByCodeIgnoreCase("PESTICIDES_FUNGICIDES")
                .map(ProductCategory::getId).orElseThrow();
        fertilizerCatId = categoryRepository.findByCodeIgnoreCase("FERTILIZERS")
                .map(ProductCategory::getId).orElseThrow();
        bioStimulantCatId = categoryRepository.findByCodeIgnoreCase("BIO_STIMULANTS")
                .map(ProductCategory::getId).orElseThrow();

        // Onboard Seller 1 (holds PESTICIDE_RETAIL license only)
        seller1Token = onboardSeller("seller1_krishi", "TL-MAH-P3-001", LicenseType.PESTICIDE_RETAIL, "LIC-PEST-001");

        // Onboard Seller 2 (holds FERTILIZER_RETAIL license only)
        seller2Token = onboardSeller("seller2_agro", "TL-MAH-P3-002", LicenseType.FERTILIZER_RETAIL, "LIC-FERT-002");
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

    private String onboardSeller(String username, String tradeLicense, LicenseType licenseType, String licenseNumber) throws Exception {
        // 1. Register new user
        RegisterRequest regReq = new RegisterRequest();
        regReq.setUsername(username);
        regReq.setEmail(username + "@example.com");
        regReq.setPassword("Pomegranate@2026");
        regReq.setFullName("Test Business " + username);
        regReq.setPhoneNumber("+919811" + (System.currentTimeMillis() % 1000000));
        regReq.setPreferredLanguage("en");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regReq)))
                .andExpect(status().isCreated());

        String userToken = obtainAccessToken(username, "Pomegranate@2026");

        // 2. Submit application
        SellerApplicationRequest appReq = new SellerApplicationRequest();
        appReq.setBusinessName("Agri Store " + username);
        appReq.setTradeLicenseNumber(tradeLicense);
        appReq.setGstin("27AAAAA0000A1Z5");
        appReq.setStoreAddress("Shop 10, Agri Market, Solapur");
        appReq.setDistrict("Solapur");
        appReq.setTaluka("Pandharpur");
        appReq.setPincode("413304");
        appReq.setLatitude(17.6778);
        appReq.setLongitude(75.3283);
        appReq.setSupportsDelivery(true);
        appReq.setDeliveryRadiusKm(25.0);

        MvcResult appRes = mockMvc.perform(post("/api/v1/sellers/apply")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(appReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Long appId = objectMapper.readTree(appRes.getResponse().getContentAsString()).get("id").asLong();

        // 3. Upload license
        MockMultipartFile mockFile = new MockMultipartFile(
                "file", "license.pdf", "application/pdf", "%PDF-1.4 statutory license".getBytes()
        );
        mockMvc.perform(multipart("/api/v1/sellers/applications/" + appId + "/licenses")
                        .file(mockFile)
                        .header("Authorization", "Bearer " + userToken)
                        .param("licenseType", licenseType.name())
                        .param("licenseNumber", licenseNumber)
                        .param("issuingAuthority", "District Agriculture Office, Solapur")
                        .param("validFrom", LocalDate.now().toString())
                        .param("validUntil", LocalDate.now().plusYears(3).toString()))
                .andExpect(status().isCreated());

        // 4. Admin approves application
        AdminReviewRequest reviewReq = new AdminReviewRequest();
        reviewReq.setDecision(ApplicationStatus.APPROVED);
        reviewReq.setAdminNotes("Physical shop inspected; statutory retail license validated.");

        mockMvc.perform(patch("/api/v1/admin/seller-applications/" + appId + "/review")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reviewReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationStatus").value("APPROVED"));

        return userToken;
    }

    @Test
    @DisplayName("Public can browse categories without authentication")
    void testPublicBrowseCategories() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[*].code", hasItem("PESTICIDES_FUNGICIDES")))
                .andExpect(jsonPath("$[*].code", hasItem("FERTILIZERS")))
                .andExpect(jsonPath("$[*].code", hasItem("MICRONUTRIENTS")))
                .andExpect(jsonPath("$[*].code", hasItem("BIO_STIMULANTS")))
                .andExpect(jsonPath("$[*].code", hasItem("OTHER_INPUTS")));
    }

    @Test
    @DisplayName("Public can browse products with search and category filters")
    void testPublicBrowseProducts() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("crop", "Pomegranate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("Unauthenticated requests to seller endpoints must be rejected with 401/403")
    void testUnauthenticatedRequestsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/seller/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/seller/inventory"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Non-seller user (Farmer) cannot access seller product or inventory endpoints (403)")
    void testNonSellerCannotAccessSellerEndpoints() throws Exception {
        mockMvc.perform(get("/api/v1/seller/inventory")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());

        ProductCreateRequest req = new ProductCreateRequest();
        req.setCategoryId(pesticideCatId);
        req.setBrandName("Unauthorized Brand");
        req.setGenericChemicalName("Chemical X");
        req.setManufacturer("Acme Corp");
        req.setStandardPackSize("1 kg");

        mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("License upload rejects license end date in the past (Phase 2 Expiry Gap Fix)")
    void testLicenseUploadRejectsPastExpiryDate() throws Exception {
        // Farmer submits application
        SellerApplicationRequest appReq = new SellerApplicationRequest();
        appReq.setBusinessName("Past License Store");
        appReq.setTradeLicenseNumber("TL-PAST-999");
        appReq.setGstin("27AAAAA9999A1Z5");
        appReq.setStoreAddress("Shop 99, Market");
        appReq.setDistrict("Solapur");
        appReq.setTaluka("Pandharpur");
        appReq.setPincode("413304");
        appReq.setLatitude(17.6778);
        appReq.setLongitude(75.3283);

        MvcResult appRes = mockMvc.perform(post("/api/v1/sellers/apply")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(appReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Long appId = objectMapper.readTree(appRes.getResponse().getContentAsString()).get("id").asLong();

        MockMultipartFile mockFile = new MockMultipartFile(
                "file", "license.pdf", "application/pdf", "%PDF-1.4 test".getBytes()
        );

        // Upload with validUntil in the past
        mockMvc.perform(multipart("/api/v1/sellers/applications/" + appId + "/licenses")
                        .file(mockFile)
                        .header("Authorization", "Bearer " + farmerToken)
                        .param("licenseType", "PESTICIDE_RETAIL")
                        .param("licenseNumber", "LIC-PAST-001")
                        .param("issuingAuthority", "DAO")
                        .param("validFrom", LocalDate.now().minusYears(2).toString())
                        .param("validUntil", LocalDate.now().minusDays(1).toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("License validity end date cannot be in the past")));
    }

    @Test
    @DisplayName("Statutory gating: Seller without fertilizer license cannot list fertilizer product")
    void testStatutoryGatingRejectsUnauthorizedCategory() throws Exception {
        // Seller 1 only has PESTICIDE_RETAIL license; attempts to create product in FERTILIZERS
        ProductCreateRequest req = new ProductCreateRequest();
        req.setCategoryId(fertilizerCatId);
        req.setBrandName("Super NPK 19-19-19");
        req.setGenericChemicalName("Water Soluble NPK 19-19-19");
        req.setManufacturer("Kisan Agro Chemicals");
        req.setStandardPackSize("1 kg");
        req.setTargetCrop("Pomegranate");
        req.setToxicityClassification(ToxicityBand.NOT_APPLICABLE);

        mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("Seller is not licensed to list products in category")));
    }

    @Test
    @DisplayName("Authorized seller successfully creates product with label instructions")
    void testAuthorizedSellerCreatesProductWithLabelInstructions() throws Exception {
        // Seller 1 has PESTICIDE_RETAIL license; creates product in PESTICIDES_FUNGICIDES
        ProductCreateRequest req = new ProductCreateRequest();
        req.setCategoryId(pesticideCatId);
        req.setBrandName("Blitox 50 WP");
        req.setGenericChemicalName("Copper Oxychloride 50% WP");
        req.setManufacturer("Tata Rallis India");
        req.setRegulatoryRegistrationNumber("CIR-12345/2020");
        req.setStandardPackSize("500 g");
        req.setTargetCrop("Pomegranate");
        req.setToxicityClassification(ToxicityBand.BLUE_BAND);
        req.setRequiresPrescription(false);

        ProductLabelInstructionDto inst = new ProductLabelInstructionDto();
        inst.setTargetDiseaseOrPest("bacterial_blight");
        inst.setRecommendedDosage("2.5 g / L water");
        inst.setWaitingPeriodDaysPhi(15);
        inst.setApplicationMethod("Foliar Spray");
        inst.setContraindications("Do not mix with alkaline substances or lime sulfur.");
        inst.setValidationSource("ICAR-NRCP Disease Management Schedule");
        req.setLabelInstructions(List.of(inst));

        MvcResult result = mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.brandName").value("Blitox 50 WP"))
                .andExpect(jsonPath("$.toxicityClassification").value("BLUE_BAND"))
                .andExpect(jsonPath("$.labelInstructions[0].targetDiseaseOrPest").value("bacterial_blight"))
                .andExpect(jsonPath("$.labelInstructions[0].waitingPeriodDaysPhi").value(15))
                .andReturn();

        Long productId = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();

        // Verify public detail endpoint
        mockMvc.perform(get("/api/v1/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.brandName").value("Blitox 50 WP"));
    }

    @Test
    @DisplayName("IDOR defense: Seller 2 cannot update Seller 1's product")
    void testIdorDefenseProductUpdate() throws Exception {
        // Seller 1 creates product
        ProductCreateRequest req = new ProductCreateRequest();
        req.setCategoryId(pesticideCatId);
        req.setBrandName("Copper Shield 50");
        req.setGenericChemicalName("Copper Oxychloride");
        req.setManufacturer("National Agrochemicals");
        req.setStandardPackSize("1 kg");

        MvcResult createRes = mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        Long productId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asLong();

        // Seller 2 attempts to update Seller 1's product
        ProductUpdateRequest updateReq = new ProductUpdateRequest();
        updateReq.setBrandName("Hijacked Brand Name");

        mockMvc.perform(put("/api/v1/seller/products/" + productId)
                        .header("Authorization", "Bearer " + seller2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("Access denied: You do not own this product")));
    }

    @Test
    @DisplayName("Inventory validation: Selling price exceeding MRP is rejected with 400")
    void testInventoryRejectsSellingPriceExceedingMrp() throws Exception {
        // Seller 1 creates product in pesticide category
        ProductCreateRequest prodReq = new ProductCreateRequest();
        prodReq.setCategoryId(pesticideCatId);
        prodReq.setBrandName("Kocide 3000");
        prodReq.setGenericChemicalName("Copper Hydroxide 46.1% DF");
        prodReq.setManufacturer("Corteva Agriscience");
        prodReq.setStandardPackSize("500 g");

        MvcResult prodRes = mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(prodReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Long productId = objectMapper.readTree(prodRes.getResponse().getContentAsString()).get("id").asLong();

        // Try adding inventory where selling price (550.00) > MRP (500.00)
        SellerInventoryItemRequest invReq = new SellerInventoryItemRequest();
        invReq.setProductId(productId);
        invReq.setStockQuantity(20);
        invReq.setUnitOfMeasure("PACK");
        invReq.setMrpInr(new BigDecimal("500.00"));
        invReq.setSellingPriceInr(new BigDecimal("550.00")); // VIOLATION!
        invReq.setBatchNumber("BATCH-2026-X1");

        mockMvc.perform(post("/api/v1/seller/inventory")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("cannot exceed MRP")));
    }

    @Test
    @DisplayName("Inventory validation: Negative stock quantity is rejected with 400")
    void testInventoryRejectsNegativeStock() throws Exception {
        ProductCreateRequest prodReq = new ProductCreateRequest();
        prodReq.setCategoryId(pesticideCatId);
        prodReq.setBrandName("Valid Product For Neg Stock Test");
        prodReq.setGenericChemicalName("Generic Test Formulation");
        prodReq.setManufacturer("Safe Ag");
        prodReq.setStandardPackSize("1 L");

        MvcResult prodRes = mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(prodReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Long productId = objectMapper.readTree(prodRes.getResponse().getContentAsString()).get("id").asLong();

        SellerInventoryItemRequest invReq = new SellerInventoryItemRequest();
        invReq.setProductId(productId);
        invReq.setStockQuantity(-5); // VIOLATION!
        invReq.setUnitOfMeasure("BOTTLE");
        invReq.setMrpInr(new BigDecimal("300.00"));
        invReq.setSellingPriceInr(new BigDecimal("280.00"));

        mockMvc.perform(post("/api/v1/seller/inventory")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invReq)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Statutory inventory gating: Seller cannot stock product from unlicensed category")
    void testStatutoryGatingRejectsStockingUnlicensedCategory() throws Exception {
        // Seller 2 (fertilizer licensed) creates a fertilizer product
        ProductCreateRequest fertReq = new ProductCreateRequest();
        fertReq.setCategoryId(fertilizerCatId);
        fertReq.setBrandName("Mahadhan 00-52-34");
        fertReq.setGenericChemicalName("Monopotassium Phosphate");
        fertReq.setManufacturer("Deepak Fertilisers");
        fertReq.setStandardPackSize("1 kg");

        MvcResult prodRes = mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + seller2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(fertReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Long fertProdId = objectMapper.readTree(prodRes.getResponse().getContentAsString()).get("id").asLong();

        // Seller 1 (holds PESTICIDE_RETAIL only) attempts to stock Seller 2's fertilizer product
        SellerInventoryItemRequest invReq = new SellerInventoryItemRequest();
        invReq.setProductId(fertProdId);
        invReq.setStockQuantity(10);
        invReq.setUnitOfMeasure("KG");
        invReq.setMrpInr(new BigDecimal("220.00"));
        invReq.setSellingPriceInr(new BigDecimal("200.00"));

        mockMvc.perform(post("/api/v1/seller/inventory")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("Seller is not licensed to stock")));
    }

    @Test
    @DisplayName("IDOR defense: Seller 2 cannot update or delete Seller 1's inventory")
    void testIdorDefenseInventoryUpdate() throws Exception {
        // Seller 1 creates product and stocks it
        ProductCreateRequest prodReq = new ProductCreateRequest();
        prodReq.setCategoryId(pesticideCatId);
        prodReq.setBrandName("Streptocycline 90:10");
        prodReq.setGenericChemicalName("Streptomycin Sulphate + Tetracycline Hydrochloride");
        prodReq.setManufacturer("Hindustan Antibiotics");
        prodReq.setStandardPackSize("6 g pouch");

        MvcResult prodRes = mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(prodReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Long productId = objectMapper.readTree(prodRes.getResponse().getContentAsString()).get("id").asLong();

        SellerInventoryItemRequest invReq = new SellerInventoryItemRequest();
        invReq.setProductId(productId);
        invReq.setStockQuantity(50);
        invReq.setUnitOfMeasure("POUCH");
        invReq.setMrpInr(new BigDecimal("60.00"));
        invReq.setSellingPriceInr(new BigDecimal("55.00"));
        invReq.setBatchNumber("HA-2026-09");
        invReq.setExpiryDate(LocalDate.now().plusYears(2));

        MvcResult invRes = mockMvc.perform(post("/api/v1/seller/inventory")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Long invId = objectMapper.readTree(invRes.getResponse().getContentAsString()).get("id").asLong();

        // Seller 2 attempts to modify Seller 1's inventory
        InventoryStockUpdateRequest updateReq = new InventoryStockUpdateRequest();
        updateReq.setStockQuantity(0);

        mockMvc.perform(put("/api/v1/seller/inventory/" + invId)
                        .header("Authorization", "Bearer " + seller2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("Access denied: You do not own this inventory item")));

        // Seller 2 attempts to delete Seller 1's inventory
        mockMvc.perform(delete("/api/v1/seller/inventory/" + invId)
                        .header("Authorization", "Bearer " + seller2Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(containsString("Access denied: You do not own this inventory item")));

        // Seller 1 legitimately updates own inventory
        updateReq.setStockQuantity(45);
        updateReq.setSellingPriceInr(new BigDecimal("52.00"));

        mockMvc.perform(put("/api/v1/seller/inventory/" + invId)
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockQuantity").value(45))
                .andExpect(jsonPath("$.sellingPriceInr").value(52.00));
    }

    @Test
    @DisplayName("Inactive product lookup: public/farmers get 404, admin can still inspect")
    void testInactiveProductLookupPolicy() throws Exception {
        // Seller 1 creates an active product
        ProductCreateRequest prodReq = new ProductCreateRequest();
        prodReq.setCategoryId(pesticideCatId);
        prodReq.setBrandName("Active Then Inactive Product");
        prodReq.setGenericChemicalName("Chemical Formulation Z");
        prodReq.setManufacturer("Agro Tech Ltd");
        prodReq.setStandardPackSize("500 ml");

        MvcResult prodRes = mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(prodReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Long productId = objectMapper.readTree(prodRes.getResponse().getContentAsString()).get("id").asLong();

        // 1. Verify active product is accessible publicly
        mockMvc.perform(get("/api/v1/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brandName").value("Active Then Inactive Product"));

        // 2. Seller deactivates product
        ProductUpdateRequest updateReq = new ProductUpdateRequest();
        updateReq.setActive(false);

        mockMvc.perform(put("/api/v1/seller/products/" + productId)
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // 3. Unauthenticated public request to inactive product returns 404 Not Found
        mockMvc.perform(get("/api/v1/products/" + productId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(containsString("Product not found with ID: " + productId)));

        // 4. Authenticated farmer request returns 404 Not Found
        mockMvc.perform(get("/api/v1/products/" + productId)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isNotFound());

        // 5. Authenticated non-owning seller returns 404 Not Found
        mockMvc.perform(get("/api/v1/products/" + productId)
                        .header("Authorization", "Bearer " + seller2Token))
                .andExpect(status().isNotFound());

        // 6. Administrator retains legitimate access for inspection
        mockMvc.perform(get("/api/v1/products/" + productId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId))
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    @DisplayName("Seller suspension deactivates category authorizations; unexpired ones reactivate upon admin reactivation")
    void testSuspensionAndReactivationCategoryAuthorizations() throws Exception {
        // Find seller profile for seller1_krishi
        MvcResult profileRes = mockMvc.perform(get("/api/v1/seller/profile")
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isOk())
                .andReturn();
        Long sellerId = objectMapper.readTree(profileRes.getResponse().getContentAsString()).get("id").asLong();

        // Admin suspends seller1
        UpdateSellerStatusRequest suspendReq = new UpdateSellerStatusRequest();
        suspendReq.setActive(false);
        suspendReq.setReason("Administrative suspension test");

        mockMvc.perform(patch("/api/v1/admin/sellers/" + sellerId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(suspendReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // Attempting to add inventory while suspended must be forbidden
        ProductCreateRequest prodReq = new ProductCreateRequest();
        prodReq.setCategoryId(pesticideCatId);
        prodReq.setBrandName("Suspended State Product");
        prodReq.setGenericChemicalName("Chemical");
        prodReq.setManufacturer("Acme");
        prodReq.setStandardPackSize("1 kg");

        mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(prodReq)))
                .andExpect(status().isForbidden());

        // Admin reactivates seller1
        UpdateSellerStatusRequest reactivateReq = new UpdateSellerStatusRequest();
        reactivateReq.setActive(true);
        reactivateReq.setReason("Administrative reactivation test");

        mockMvc.perform(patch("/api/v1/admin/sellers/" + sellerId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reactivateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        // Seller can now list product again as license is unexpired
        mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(prodReq)))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Deterministic concurrency: Stale update based on older version returns HTTP 409 Conflict with actionable message")
    void testStaleInventoryUpdateReturnsConflict() throws Exception {
        // Create product
        ProductCreateRequest prodReq = new ProductCreateRequest();
        prodReq.setCategoryId(pesticideCatId);
        prodReq.setBrandName("Concurrency Governed Product");
        prodReq.setGenericChemicalName("Propiconazole 25% EC");
        prodReq.setManufacturer("Syngenta");
        prodReq.setStandardPackSize("250 ml");

        MvcResult prodRes = mockMvc.perform(post("/api/v1/seller/products")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(prodReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long productId = objectMapper.readTree(prodRes.getResponse().getContentAsString()).get("id").asLong();

        // Create initial inventory: stock = 100, version = 0
        SellerInventoryItemRequest invReq = new SellerInventoryItemRequest();
        invReq.setProductId(productId);
        invReq.setStockQuantity(100);
        invReq.setUnitOfMeasure("BOTTLE");
        invReq.setMrpInr(new BigDecimal("450.00"));
        invReq.setSellingPriceInr(new BigDecimal("400.00"));

        MvcResult invRes = mockMvc.perform(post("/api/v1/seller/inventory")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long invId = objectMapper.readTree(invRes.getResponse().getContentAsString()).get("id").asLong();
        Long initialVersion = objectMapper.readTree(invRes.getResponse().getContentAsString()).get("version").asLong();

        // Transaction 1: legitimately updates inventory from version 0 to 1
        InventoryStockUpdateRequest update1 = new InventoryStockUpdateRequest();
        update1.setStockQuantity(80);
        update1.setVersion(initialVersion); // version 0

        mockMvc.perform(put("/api/v1/seller/inventory/" + invId)
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockQuantity").value(80))
                .andExpect(jsonPath("$.version").value(initialVersion + 1));

        // Transaction 2 (Concurrent/Stale transaction that read version 0 before Tx1 committed):
        // Attempts to update inventory still holding stale version 0
        InventoryStockUpdateRequest staleUpdate = new InventoryStockUpdateRequest();
        staleUpdate.setStockQuantity(50);
        staleUpdate.setVersion(initialVersion); // Stale version 0!

        mockMvc.perform(put("/api/v1/seller/inventory/" + invId)
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(staleUpdate)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value(containsString("The inventory record was updated by another operation. Please refresh the inventory details and retry.")));

        // Final database integrity verification: stock must remain 80 (Tx1), NOT overwritten to 50
        mockMvc.perform(get("/api/v1/seller/inventory/" + invId)
                        .header("Authorization", "Bearer " + seller1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockQuantity").value(80));
    }
}
