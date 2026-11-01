package com.pomegranate.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomegranate.backend.dto.marketplace.*;
import com.pomegranate.backend.dto.request.LoginRequest;
import com.pomegranate.backend.dto.request.RegisterRequest;
import com.pomegranate.backend.dto.response.AuthResponse;
import com.pomegranate.backend.entity.User;
import com.pomegranate.backend.entity.marketplace.*;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.repository.marketplace.*;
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
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FulfillmentIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductCategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SellerRepository sellerRepository;

    @Autowired
    private SellerInventoryRepository inventoryRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private StatutoryTaxRateRepository statutoryTaxRateRepository;

    private String farmerToken;
    private String sellerToken;
    private String adminToken;
    private String otherFarmerToken;

    private Long orderId;

    @BeforeEach
    void setupData() throws Exception {
        adminToken = obtainAccessToken("admin_system", "Pomegranate@2026");
        farmerToken = obtainAccessToken("farmer_ramesh", "Pomegranate@2026");

        String suffix = UUID.randomUUID().toString().substring(0, 6);

        RegisterRequest regReq = new RegisterRequest(
                "farmer_other_" + suffix, "other_" + suffix + "@pomeshield.com",
                "Pomegranate@2026", "Other Farmer", "+919876543299", "en", "ROLE_FARMER");
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regReq)))
                .andExpect(status().isCreated());
        otherFarmerToken = obtainAccessToken("farmer_other_" + suffix, "Pomegranate@2026");

        String sellerUsername = "seller_ful_" + suffix;
        sellerToken = onboardSeller(sellerUsername, "TL-FUL-" + suffix, LicenseType.PESTICIDE_RETAIL, "LIC-FUL-" + suffix);

        User sellerUser = userRepository.findByUsername(sellerUsername).orElseThrow();
        Seller seller = sellerRepository.findByUserId(sellerUser.getId()).orElseThrow();

        ProductCategory cat = categoryRepository.findByCodeIgnoreCase("PESTICIDES_FUNGICIDES").orElseThrow();

        Product product = new Product();
        product.setCategory(cat);
        product.setBrandName("Copper Shield " + suffix);
        product.setGenericChemicalName("Copper Hydroxide 77% WP");
        product.setManufacturer("AgroChem Labs");
        product.setStandardPackSize("1 kg");
        product.setTargetCrop("Pomegranate");
        product.setActive(true);
        product = productRepository.save(product);

        SellerInventory inventory = new SellerInventory();
        inventory.setSeller(seller);
        inventory.setProduct(product);
        inventory.setBatchNumber("BATCH-" + suffix);
        inventory.setStockQuantity(50);
        inventory.setReservedQuantity(0);
        inventory.setUnitOfMeasure("KG");
        inventory.setMrpInr(new BigDecimal("950.00"));
        inventory.setSellingPriceInr(new BigDecimal("850.00"));
        inventory.setAvailable(true);
        inventory = inventoryRepository.save(inventory);

        // Treatment request
        TreatmentRequestCreateRequest trReq = new TreatmentRequestCreateRequest();
        trReq.setRequiredCategoryId(cat.getId());
        trReq.setCropStage("FRUIT_DEVELOPMENT");
        trReq.setOrchardAreaAcres(4.0);
        trReq.setTargetDiseaseKey("bacterial_blight");
        trReq.setProblemDescription("Bacterial blight oily spots detected on pomegranate rind");
        trReq.setQuantityNeeded("5 kg");
        trReq.setPreferredFulfillmentMode(FulfillmentMode.DELIVERY);
        trReq.setDeliveryDistrict("Pune");
        trReq.setDeliveryTaluka("Baramati");
        trReq.setDeliveryPincode("413102");
        trReq.setUrgencyLevel(UrgencyLevel.HIGH);

        MvcResult trRes = mockMvc.perform(post("/api/v1/treatment-requests")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(trReq)))
                .andExpect(status().isCreated())
                .andReturn();

        TreatmentRequestResponse trResponse = objectMapper.readValue(
                trRes.getResponse().getContentAsString(), TreatmentRequestResponse.class);
        Long trId = trResponse.getId();

        FarmerConsentGrantRequest consentReq = new FarmerConsentGrantRequest();
        consentReq.setPurpose("QUOTATION");
        consentReq.setShareProblemDescription(true);
        consentReq.setShareLocation(true);
        consentReq.setSharePhoneNumber(true);
        consentReq.setValidityDays(7);

        mockMvc.perform(post("/api/v1/treatment-requests/" + trId + "/consent")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(consentReq)))
                .andExpect(status().isOk());

        SellerRespondMatchRequest matchResp = new SellerRespondMatchRequest(SellerMatchStatus.INTERESTED, "Can fulfill with delivery");
        mockMvc.perform(post("/api/v1/seller/requests/" + trId + "/respond")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(matchResp)))
                .andExpect(status().isOk());

        User adminUser = userRepository.findByUsername("admin_system").orElseThrow();
        StatutoryTaxRate taxRate = new StatutoryTaxRate();
        taxRate.setHsnCode("380899");
        taxRate.setJurisdictionCode("DEFAULT");
        taxRate.setCgstRate(BigDecimal.valueOf(2.50));
        taxRate.setSgstRate(BigDecimal.valueOf(2.50));
        taxRate.setIgstRate(BigDecimal.valueOf(5.00));
        taxRate.setValidFrom(LocalDate.now().minusMonths(1));
        taxRate.setValidTo(LocalDate.now().plusYears(1));
        taxRate.setValidationSource("Statutory Agricultural Input Schedule - Maharashtra");
        taxRate.setApprovedByUser(adminUser);
        taxRate.setApprovedAt(java.time.Instant.now());
        taxRate.setApprovalStatus(TaxApprovalStatus.ACTIVE);
        statutoryTaxRateRepository.save(taxRate);

        CreateQuotationDraftRequest quoteDraft = new CreateQuotationDraftRequest();
        quoteDraft.setTreatmentRequestId(trId);
        quoteDraft.setFarmerUserId(userRepository.findByUsername("farmer_ramesh").get().getId());
        quoteDraft.setNotes("Delivered directly to orchard gate");

        AddLineItemRequest itemReq = new AddLineItemRequest(
                inventory.getId(), product.getId(), 2, new BigDecimal("850.00"), "380899", "Notes");
        quoteDraft.setItems(Collections.singletonList(itemReq));

        MvcResult qDraftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(quoteDraft)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDTO = objectMapper.readValue(qDraftRes.getResponse().getContentAsString(), QuotationDTO.class);
        Long quotationId = qDTO.getId();

        mockMvc.perform(post("/api/v1/quotations/seller/" + quotationId + "/submit")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/quotations/farmer/" + quotationId + "/accept")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AcceptRevisionRequest(1))))
                .andExpect(status().isOk());

        // Checkout order
        CheckoutRequest checkoutReq = new CheckoutRequest();
        checkoutReq.setQuotationId(quotationId);
        checkoutReq.setShippingAddress("Farm Plot 12, Baramati, Pune 413102");
        checkoutReq.setContactPhone("+91 98220 12345");
        checkoutReq.setPaymentMethod("ONLINE");

        MvcResult checkoutRes = mockMvc.perform(post("/api/v1/orders/checkout")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andReturn();

        CheckoutResponse checkoutResponse = objectMapper.readValue(
                checkoutRes.getResponse().getContentAsString(), CheckoutResponse.class);
        orderId = checkoutResponse.getOrderId();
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
        RegisterRequest regReq = new RegisterRequest(
                username, username + "@pomeshield.com",
                "Pomegranate@2026", "Business " + username, "+919844" + (System.nanoTime() % 1000000), "en", "ROLE_FARMER");
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regReq)))
                .andExpect(status().isCreated());

        String token = obtainAccessToken(username, "Pomegranate@2026");

        SellerApplicationRequest appReq = new SellerApplicationRequest();
        appReq.setBusinessName("Store " + username);
        appReq.setTradeLicenseNumber(tradeLicense);
        appReq.setGstin("27AAAAA0000A1Z5");
        appReq.setStoreAddress("Shop 1, Market Yard, Baramati");
        appReq.setDistrict("Pune");
        appReq.setTaluka("Baramati");
        appReq.setPincode("413102");
        appReq.setLatitude(18.15);
        appReq.setLongitude(74.58);
        appReq.setSupportsDelivery(true);
        appReq.setDeliveryRadiusKm(30.0);

        MvcResult appRes = mockMvc.perform(post("/api/v1/sellers/apply")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(appReq)))
                .andExpect(status().isCreated())
                .andReturn();

        SellerApplicationResponse app = objectMapper.readValue(appRes.getResponse().getContentAsString(), SellerApplicationResponse.class);

        MockMultipartFile file = new MockMultipartFile("file", "license.pdf", "application/pdf", "%PDF-1.4 mock".getBytes());
        mockMvc.perform(multipart("/api/v1/sellers/applications/" + app.getId() + "/licenses")
                        .file(file)
                        .param("licenseType", licenseType.name())
                        .param("licenseNumber", licenseNumber)
                        .param("issuingAuthority", "Govt of Maharashtra")
                        .param("validFrom", LocalDate.now().toString())
                        .param("validUntil", LocalDate.now().plusYears(3).toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated());

        AdminReviewRequest revReq = new AdminReviewRequest();
        revReq.setDecision(ApplicationStatus.APPROVED);
        revReq.setAdminNotes("Authorized retail dealer");
        revReq.setAuthorizedCategories(List.of("PESTICIDES_FUNGICIDES"));

        mockMvc.perform(patch("/api/v1/admin/seller-applications/" + app.getId() + "/review")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(revReq)))
                .andExpect(status().isOk());

        return obtainAccessToken(username, "Pomegranate@2026");
    }

    @Test
    @DisplayName("Fulfilment Lifecycle: CREATED -> CONFIRMED -> READY_FOR_PICKUP -> DISPATCHED -> DELIVERED")
    void testCompleteFulfillmentLifecycleTransitions() throws Exception {
        // Step 1: Confirm order by seller
        UpdateFulfillmentRequest confirmReq = new UpdateFulfillmentRequest(
                OrderFulfillmentStatus.CONFIRMED, null, "Order confirmed and queued for packaging");

        mockMvc.perform(patch("/api/v1/orders/" + orderId + "/fulfillment")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(confirmReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fulfillmentStatus").value("CONFIRMED"));

        // Step 2: Ready for Pickup
        UpdateFulfillmentRequest readyReq = new UpdateFulfillmentRequest(
                OrderFulfillmentStatus.READY_FOR_PICKUP, null, "Packed in corrugated export box");

        mockMvc.perform(patch("/api/v1/orders/" + orderId + "/fulfillment")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(readyReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fulfillmentStatus").value("READY_FOR_PICKUP"));

        // Step 3: Dispatched with tracking number
        UpdateFulfillmentRequest dispatchReq = new UpdateFulfillmentRequest(
                OrderFulfillmentStatus.DISPATCHED, "TRK-MH-9988", "Handed over to agri-logistics driver");

        mockMvc.perform(patch("/api/v1/orders/" + orderId + "/fulfillment")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dispatchReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fulfillmentStatus").value("DISPATCHED"));

        // Step 4: Delivered
        UpdateFulfillmentRequest deliveredReq = new UpdateFulfillmentRequest(
                OrderFulfillmentStatus.DELIVERED, "TRK-MH-9988", "Delivered safely at orchard entrance");

        mockMvc.perform(patch("/api/v1/orders/" + orderId + "/fulfillment")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deliveredReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fulfillmentStatus").value("DELIVERED"));

        // Verify state persisted in DB
        Order persisted = orderRepository.findById(orderId).orElseThrow();
        assertThat(persisted.getFulfillmentStatus()).isEqualTo(OrderFulfillmentStatus.DELIVERED);
    }

    @Test
    @DisplayName("Role-Based Order Retrieval: Farmer, Seller, Admin isolation")
    void testOrderRoleIsolationAndAccessControl() throws Exception {
        // Farmer retrieves their orders
        mockMvc.perform(get("/api/v1/orders/farmer")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].orderId").value(orderId));

        // Other farmer has no orders
        mockMvc.perform(get("/api/v1/orders/farmer")
                        .header("Authorization", "Bearer " + otherFarmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));

        // Seller retrieves their orders
        mockMvc.perform(get("/api/v1/orders/seller")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].orderId").value(orderId));

        // Admin retrieves all platform orders
        mockMvc.perform(get("/api/v1/orders/admin")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        // Unauthorized user cannot update fulfillment (Farmer cannot change fulfillment)
        UpdateFulfillmentRequest illicitReq = new UpdateFulfillmentRequest(
                OrderFulfillmentStatus.DELIVERED, "Trying to mark self delivered", null);

        mockMvc.perform(patch("/api/v1/orders/" + orderId + "/fulfillment")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(illicitReq)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Order Cancellation: Farmer cancels order and restores inventory stock")
    void testOrderCancellationAndStockRestoration() throws Exception {
        // Initial inventory stock
        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
        Long inventoryId = items.get(0).getSellerInventory().getId();
        int initialStock = inventoryRepository.findById(inventoryId).orElseThrow().getStockQuantity();

        // Farmer cancels created order
        CancelOrderRequest cancelReq = new CancelOrderRequest("Crop stage changed, cancelled by farmer");

        mockMvc.perform(post("/api/v1/orders/" + orderId + "/cancel")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cancelReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fulfillmentStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.cancellationReason").value("Crop stage changed, cancelled by farmer"));

        // Verify inventory stock was restored
        int restoredStock = inventoryRepository.findById(inventoryId).orElseThrow().getStockQuantity();
        assertThat(restoredStock).isEqualTo(initialStock + items.get(0).getQuantity());

        // Verifying order cannot be cancelled again
        mockMvc.perform(post("/api/v1/orders/" + orderId + "/cancel")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cancelReq)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Order Tracking: Seller dispatches order with tracking number")
    void testOrderDispatchWithTrackingNumber() throws Exception {
        UpdateFulfillmentRequest dispatchReq = new UpdateFulfillmentRequest(
                OrderFulfillmentStatus.DISPATCHED, "DTDC-EXP-445566", "Package handed over to DTDC courier");

        mockMvc.perform(patch("/api/v1/orders/" + orderId + "/fulfillment")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dispatchReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fulfillmentStatus").value("DISPATCHED"))
                .andExpect(jsonPath("$.trackingNumber").value("DTDC-EXP-445566"));

        Order order = orderRepository.findById(orderId).orElseThrow();
        assertThat(order.getTrackingNumber()).isEqualTo("DTDC-EXP-445566");
    }

    @Test
    @DisplayName("Seller Dashboard: Real-time metrics and order history")
    void testSellerDashboardMetrics() throws Exception {
        mockMvc.perform(get("/api/v1/seller/dashboard")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProducts").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.activeProducts").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.totalOrders").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.pendingOrders").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.recentOrders").isArray());
    }

    @Test
    @DisplayName("Admin Product Moderation: Toggle active status and query catalog")
    void testAdminProductModeration() throws Exception {
        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
        Long productId = items.get(0).getProduct().getId();

        // Deactivate product
        mockMvc.perform(patch("/api/v1/admin/products/" + productId + "/status?active=false")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // Query admin catalog
        mockMvc.perform(get("/api/v1/admin/products?active=false")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].active").value(false));

        // Reactivate product
        mockMvc.perform(patch("/api/v1/admin/products/" + productId + "/status?active=true")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
    }
}
