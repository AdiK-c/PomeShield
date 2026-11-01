package com.pomegranate.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomegranate.backend.dto.marketplace.*;
import com.pomegranate.backend.dto.request.LoginRequest;
import com.pomegranate.backend.dto.request.RegisterRequest;
import com.pomegranate.backend.dto.response.AuthResponse;
import com.pomegranate.backend.entity.Role;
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
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class MarketplaceComprehensiveE2EIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SellerRepository sellerRepository;

    @Autowired
    private ProductCategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SellerInventoryRepository inventoryRepository;

    @Autowired
    private StatutoryTaxRateRepository statutoryTaxRateRepository;

    @Autowired
    private TreatmentRequestRepository treatmentRequestRepository;

    @Autowired
    private QuotationRepository quotationRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private OrderSettlementReceiptRepository receiptRepository;

    @Autowired
    private TreatmentRequestSellerMatchRepository matchRepository;

    private String adminToken;
    private String farmerToken;
    private String sellerToken;

    private User adminUser;
    private User farmerUser;
    private User sellerUser;
    private Seller seller;
    private ProductCategory category;
    private Product product;
    private SellerInventory inventory;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = obtainAccessToken("admin_system", "Pomegranate@2026");
        adminUser = userRepository.findByUsername("admin_system").orElseThrow();

        farmerToken = obtainAccessToken("farmer_ramesh", "Pomegranate@2026");
        farmerUser = userRepository.findByUsername("farmer_ramesh").orElseThrow();

        // Onboard a verified seller for tests
        sellerToken = onboardSeller("seller_e2e_suite", "TL-E2E-001", LicenseType.PESTICIDE_RETAIL, "LIC-E2E-001");
        sellerUser = userRepository.findByUsername("seller_e2e_suite").orElseThrow();
        seller = sellerRepository.findByUserId(sellerUser.getId()).orElseThrow();

        category = categoryRepository.findByCodeIgnoreCase("PESTICIDES_FUNGICIDES")
                .orElseGet(() -> categoryRepository.findAll().get(0));

        // Create product under category
        product = new Product();
        product.setCategory(category);
        product.setBrandName("Streptocycline Gold");
        product.setGenericChemicalName("Streptomycin Sulphate 90% + Tetracycline Hydrochloride 10%");
        product.setManufacturer("Hindustan Antibiotics");
        product.setStandardPackSize("50g");
        product.setTargetCrop("Pomegranate");
        product.setActive(true);
        product = productRepository.save(product);

        // Add inventory
        inventory = new SellerInventory();
        inventory.setSeller(seller);
        inventory.setProduct(product);
        inventory.setBatchNumber("BATCH-E2E-999");
        inventory.setStockQuantity(100);
        inventory.setReservedQuantity(0);
        inventory.setUnitOfMeasure("PACK");
        inventory.setMrpInr(BigDecimal.valueOf(450.0));
        inventory.setSellingPriceInr(BigDecimal.valueOf(400.0));
        inventory.setAvailable(true);
        inventory.setExpiryDate(LocalDate.now().plusMonths(12));
        inventory = inventoryRepository.save(inventory);

        // Ensure active statutory tax rate for DEFAULT and Maharashtra (intra-state 2.5% CGST + 2.5% SGST)
        statutoryTaxRateRepository.findActiveRate("380899", "DEFAULT", TaxApprovalStatus.ACTIVE, LocalDate.now()).orElseGet(() -> {
            StatutoryTaxRate str = new StatutoryTaxRate();
            str.setHsnCode("380899");
            str.setJurisdictionCode("DEFAULT");
            str.setCgstRate(BigDecimal.valueOf(2.50));
            str.setSgstRate(BigDecimal.valueOf(2.50));
            str.setIgstRate(BigDecimal.valueOf(5.00));
            str.setValidFrom(LocalDate.now().minusDays(10));
            str.setValidTo(LocalDate.now().plusYears(1));
            str.setValidationSource("Statutory Agricultural Schedule");
            str.setApprovedByUser(adminUser);
            str.setApprovalStatus(TaxApprovalStatus.ACTIVE);
            return statutoryTaxRateRepository.save(str);
        });
        statutoryTaxRateRepository.findActiveRate("380899", "27", TaxApprovalStatus.ACTIVE, LocalDate.now()).orElseGet(() -> {
            StatutoryTaxRate str = new StatutoryTaxRate();
            str.setHsnCode("380899");
            str.setJurisdictionCode("27");
            str.setCgstRate(BigDecimal.valueOf(2.50));
            str.setSgstRate(BigDecimal.valueOf(2.50));
            str.setIgstRate(BigDecimal.valueOf(5.00));
            str.setValidFrom(LocalDate.now().minusDays(10));
            str.setValidTo(LocalDate.now().plusYears(1));
            str.setValidationSource("Statutory Agricultural Schedule");
            str.setApprovedByUser(adminUser);
            str.setApprovalStatus(TaxApprovalStatus.ACTIVE);
            return statutoryTaxRateRepository.save(str);
        });
    }

    private String obtainAccessToken(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(username, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(res.getResponse().getContentAsString(), AuthResponse.class).getToken();
    }

    private void registerUser(String username, String email, String fullName, String phone) throws Exception {
        RegisterRequest regReq = new RegisterRequest();
        regReq.setUsername(username);
        regReq.setEmail(email);
        regReq.setPassword("Pomegranate@2026");
        regReq.setFullName(fullName);
        regReq.setPhoneNumber(phone);
        regReq.setPreferredLanguage("en");
        regReq.setRole(Role.ROLE_FARMER.name());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regReq)))
                .andExpect(status().isCreated());
    }

    private String onboardSeller(String username, String tradeLicense, LicenseType licType, String licNumber) throws Exception {
        if (userRepository.findByUsername(username).isEmpty()) {
            registerUser(username, username + "@example.com", "Store " + username, "+919822000000");
        }
        String sToken = obtainAccessToken(username, "Pomegranate@2026");

        SellerApplicationRequest appReq = new SellerApplicationRequest();
        appReq.setBusinessName("Store " + username);
        appReq.setTradeLicenseNumber(tradeLicense);
        appReq.setGstin("27AAAAA0000A1Z5");
        appReq.setStoreAddress("Market Yard, Pandharpur");
        appReq.setDistrict("Solapur");
        appReq.setTaluka("Pandharpur");
        appReq.setPincode("413304");
        appReq.setLatitude(17.67);
        appReq.setLongitude(75.32);
        appReq.setSupportsDelivery(true);
        appReq.setDeliveryRadiusKm(30.0);

        MvcResult appRes = mockMvc.perform(post("/api/v1/sellers/apply")
                        .header("Authorization", "Bearer " + sToken)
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
                        .header("Authorization", "Bearer " + sToken)
                        .param("licenseType", licType.name())
                        .param("licenseNumber", licNumber)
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

    @Test
    @DisplayName("Workflow A: Farmer creates treatment request -> grants consent -> seller receives request -> submits quotation -> farmer accepts")
    void testWorkflowA_FarmerTreatmentRequestConsentQuotationAcceptance() throws Exception {
        // 1. Farmer creates treatment request
        TreatmentRequestCreateRequest trReq = new TreatmentRequestCreateRequest();
        trReq.setRequiredCategoryId(category.getId());
        trReq.setCropStage("FRUIT_DEVELOPMENT");
        trReq.setOrchardAreaAcres(5.0);
        trReq.setTargetDiseaseKey("BACTERIAL_BLIGHT");
        trReq.setProblemDescription("Oily spots appearing on fruit surface");
        trReq.setQuantityNeeded("10 packs");
        trReq.setPreferredFulfillmentMode(FulfillmentMode.DELIVERY);
        trReq.setDeliveryDistrict("Solapur");
        trReq.setDeliveryTaluka("Pandharpur");
        trReq.setDeliveryPincode("413304");
        trReq.setDeliveryStateCode("27");
        trReq.setUrgencyLevel(UrgencyLevel.HIGH);

        MvcResult trRes = mockMvc.perform(post("/api/v1/treatment-requests")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(trReq)))
                .andExpect(status().isCreated())
                .andReturn();

        TreatmentRequestResponse createdTr = objectMapper.readValue(trRes.getResponse().getContentAsString(), TreatmentRequestResponse.class);
        Long trId = createdTr.getId();
        assertThat(trId).isNotNull();

        // 2. Farmer grants consent to matched seller
        FarmerConsentGrantRequest consentReq = new FarmerConsentGrantRequest();
        consentReq.setSelectedSellerIds(List.of(seller.getId()));
        consentReq.setPurpose("Seller Treatment Quotation");
        consentReq.setShareProblemDescription(true);
        consentReq.setShareLocation(true);
        consentReq.setSharePhoneNumber(true);
        consentReq.setShareExactAddress(true);
        consentReq.setShareDiagnosisSummary(true);
        consentReq.setValidityDays(30);

        mockMvc.perform(post("/api/v1/treatment-requests/" + trId + "/consent")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(consentReq)))
                .andExpect(status().isOk());

        // 3. Seller receives request and responds with interest
        SellerRespondMatchRequest respondReq = new SellerRespondMatchRequest(SellerMatchStatus.INTERESTED, "Can fulfill request");
        mockMvc.perform(post("/api/v1/seller/requests/" + trId + "/respond")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(respondReq)))
                .andExpect(status().isOk());

        // 4. Seller creates draft quotation
        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(trId);
        draftReq.setFarmerUserId(createdTr.getFarmerUserId());
        draftReq.setNotes("First revision quotation");

        AddLineItemRequest itemReq = new AddLineItemRequest(
                inventory.getId(),
                product.getId(),
                5,
                BigDecimal.valueOf(400.00),
                "380899",
                "Direct supply"
        );
        draftReq.setItems(List.of(itemReq));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andReturn();

        if (draftRes.getResponse().getStatus() != 201) {
            System.err.println("DRAFT ERROR: " + draftRes.getResponse().getContentAsString());
        }
        assertThat(draftRes.getResponse().getStatus()).isEqualTo(201);

        QuotationDTO quotationDTO = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);
        Long quoId = quotationDTO.getId();
        assertThat(quoId).isNotNull();

        // 5. Seller submits quotation
        mockMvc.perform(post("/api/v1/quotations/seller/" + quoId + "/submit")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        // 6. Farmer verifies quotation taxes and accepts
        MvcResult farmerQuoRes = mockMvc.perform(get("/api/v1/quotations/" + quoId)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentRevision.items[0].taxComponentLabel").value("CGST + SGST"))
                .andReturn();

        QuotationDTO farmerViewQuo = objectMapper.readValue(farmerQuoRes.getResponse().getContentAsString(), QuotationDTO.class);
        assertThat(farmerViewQuo.getCurrentRevision().getItems().get(0).getCgstRate()).isEqualByComparingTo("2.50");
        assertThat(farmerViewQuo.getCurrentRevision().getItems().get(0).getSgstRate()).isEqualByComparingTo("2.50");

        // Accept quotation
        mockMvc.perform(post("/api/v1/quotations/farmer/" + quoId + "/accept")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AcceptRevisionRequest(1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));
    }

    @Test
    @DisplayName("Workflow B: Accepted quotation -> checkout -> inventory reservation -> online payment -> order confirmation")
    void testWorkflowB_AcceptedQuotationCheckoutReservationOnlinePayment() throws Exception {
        Quotation quo = createSubmittedQuotationHelper();

        // 1. Checkout order
        CheckoutRequest checkoutReq = new CheckoutRequest();
        checkoutReq.setQuotationId(quo.getId());
        checkoutReq.setShippingAddress("Plot 45, Pandharpur Road, Solapur");
        checkoutReq.setContactPhone("9822012345");
        checkoutReq.setPaymentMethod("ONLINE");

        MvcResult checkoutRes = mockMvc.perform(post("/api/v1/orders/checkout")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentStatus").value("PENDING"))
                .andReturn();

        CheckoutResponse orderResp = objectMapper.readValue(checkoutRes.getResponse().getContentAsString(), CheckoutResponse.class);
        Long orderId = orderResp.getOrderId();
        assertThat(orderId).isNotNull();

        // Verify inventory reservation converted
        List<OrderItem> orderItems = orderItemRepository.findByOrderId(orderId);
        assertThat(orderItems).isNotEmpty();
        assertThat(orderItems.get(0).getReservation().getStatus()).isEqualTo(ReservationStatus.CONVERTED_TO_ORDER);

        // 2. Initiate Online Payment
        PaymentInitiateRequest payReq = new PaymentInitiateRequest();
        payReq.setOrderId(orderId);
        payReq.setGatewayName("RAZORPAY");
        payReq.setPaymentMethod("ONLINE_GATEWAY");

        MvcResult payRes = mockMvc.perform(post("/api/v1/payments/initiate")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gatewayOrderId").isNotEmpty())
                .andReturn();

        PaymentInitiateResponse payInitResp = objectMapper.readValue(payRes.getResponse().getContentAsString(), PaymentInitiateResponse.class);

        // 3. Webhook captured event
        String webhookPayload = "{"
                + "\"id\":\"evt_test_success_99\","
                + "\"event\":\"payment.captured\","
                + "\"payload\":{"
                + "  \"payment\":{"
                + "    \"entity\":{"
                + "      \"id\":\"pay_razorpay_99\","
                + "      \"order_id\":\"" + payInitResp.getGatewayOrderId() + "\","
                + "      \"amount\":" + payInitResp.getAmountInPaise() + ","
                + "      \"currency\":\"INR\""
                + "    }"
                + "  }"
                + "}"
                + "}";

        mockMvc.perform(post("/api/v1/payments/webhook/RAZORPAY")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", calculateHmac(webhookPayload, "secret_test_pomegranate_2026"))
                        .content(webhookPayload))
                .andExpect(status().isOk());

        // 4. Verify order is PAID
        Order paidOrder = orderRepository.findById(orderId).orElseThrow();
        assertThat(paidOrder.getPaymentStatus()).isEqualTo(OrderPaymentStatus.PAID);
    }

    @Test
    @DisplayName("Workflow C: Accepted quotation -> checkout -> offline direct settlement -> receipt generation")
    void testWorkflowC_AcceptedQuotationCheckoutOfflineSettlementReceipt() throws Exception {
        Quotation quo = createSubmittedQuotationHelper();

        // 1. Checkout order
        CheckoutRequest checkoutReq = new CheckoutRequest();
        checkoutReq.setQuotationId(quo.getId());
        checkoutReq.setShippingAddress("Pandharpur, Solapur");
        checkoutReq.setContactPhone("9822012345");
        checkoutReq.setPaymentMethod("ONLINE");

        MvcResult checkoutRes = mockMvc.perform(post("/api/v1/orders/checkout")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andReturn();

        CheckoutResponse orderResp = objectMapper.readValue(checkoutRes.getResponse().getContentAsString(), CheckoutResponse.class);
        Long orderId = orderResp.getOrderId();

        // 2. Seller performs offline settlement
        OfflineSettlementRequest settleReq = new OfflineSettlementRequest();
        settleReq.setOrderId(orderId);
        settleReq.setSettlementType("CASH_ON_DELIVERY");
        settleReq.setAmountInPaise(orderResp.getTotalAmountInPaise());
        settleReq.setReferenceNote("Direct cash payment at Krishi Kendra counter");

        MvcResult settleRes = mockMvc.perform(post("/api/v1/orders/offline-settlement")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(settleReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.receiptNumber").isNotEmpty())
                .andExpect(jsonPath("$.paymentStatus").value("OFFLINE_SETTLEMENT_CONFIRMED"))
                .andReturn();

        OfflineSettlementReceiptDTO receiptDTO = objectMapper.readValue(settleRes.getResponse().getContentAsString(), OfflineSettlementReceiptDTO.class);
        assertThat(receiptDTO.getReceiptNumber()).startsWith("RCP-");

        // 3. Farmer raises dispute
        OrderSettlementReceipt receipt = receiptRepository.findByOrderId(orderId).get(0);

        DisputeCreateRequest disputeReq = new DisputeCreateRequest();
        disputeReq.setReceiptId(receipt.getId());
        disputeReq.setDisputeReason("Amount discrepancy on printed cash slip");

        MvcResult dispRes = mockMvc.perform(post("/api/v1/orders/receipts/disputes")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(disputeReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.disputeStatus").value("OPEN"))
                .andReturn();

        DisputeResponseDTO dispute = objectMapper.readValue(dispRes.getResponse().getContentAsString(), DisputeResponseDTO.class);

        // 4. Admin resolves dispute
        DisputeResolveRequest resolveReq = new DisputeResolveRequest();
        resolveReq.setDisputeStatus("RESOLVED");
        resolveReq.setResolutionNotes("Verified cash book entry and matched with seller statement.");

        mockMvc.perform(patch("/api/v1/orders/receipts/disputes/" + dispute.getId() + "/resolve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resolveReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disputeStatus").value("RESOLVED"));
    }

    @Test
    @DisplayName("Workflow D: Confirmed order -> pickup/seller delivery -> tracking updates -> delivery confirmation")
    void testWorkflowD_ConfirmedOrderPickupDeliveryTracking() throws Exception {
        Quotation quo = createSubmittedQuotationHelper();

        CheckoutRequest checkoutReq = new CheckoutRequest();
        checkoutReq.setQuotationId(quo.getId());
        checkoutReq.setShippingAddress("Village Malshiras, Solapur");
        checkoutReq.setContactPhone("9822012345");
        checkoutReq.setPaymentMethod("ONLINE");

        MvcResult checkoutRes = mockMvc.perform(post("/api/v1/orders/checkout")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andReturn();

        CheckoutResponse orderResp = objectMapper.readValue(checkoutRes.getResponse().getContentAsString(), CheckoutResponse.class);
        Long orderId = orderResp.getOrderId();

        // 1. Seller confirms order
        UpdateFulfillmentRequest confirmReq = new UpdateFulfillmentRequest();
        confirmReq.setStatus(OrderFulfillmentStatus.CONFIRMED);

        mockMvc.perform(patch("/api/v1/orders/" + orderId + "/fulfillment")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(confirmReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fulfillmentStatus").value("CONFIRMED"));

        // 2. Seller dispatches with tracking number
        UpdateFulfillmentRequest dispatchReq = new UpdateFulfillmentRequest();
        dispatchReq.setStatus(OrderFulfillmentStatus.DISPATCHED);
        dispatchReq.setTrackingNumber("DEL-TRACK-2026-X99");

        mockMvc.perform(patch("/api/v1/orders/" + orderId + "/fulfillment")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dispatchReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fulfillmentStatus").value("DISPATCHED"));

        // 3. Delivery confirmation
        UpdateFulfillmentRequest deliverReq = new UpdateFulfillmentRequest();
        deliverReq.setStatus(OrderFulfillmentStatus.DELIVERED);

        mockMvc.perform(patch("/api/v1/orders/" + orderId + "/fulfillment")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deliverReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fulfillmentStatus").value("DELIVERED"));
    }

    @Test
    @DisplayName("Workflow E: Completed order -> invoice retrieval -> PDF download with correct CGST/SGST/UTGST/IGST")
    void testWorkflowE_CompletedOrderInvoiceRetrievalPdfStatutoryTaxes() throws Exception {
        Quotation quo = createSubmittedQuotationHelper();

        CheckoutRequest checkoutReq = new CheckoutRequest();
        checkoutReq.setQuotationId(quo.getId());
        checkoutReq.setShippingAddress("Baramati, Pune");
        checkoutReq.setContactPhone("9822012345");
        checkoutReq.setPaymentMethod("ONLINE");

        MvcResult checkoutRes = mockMvc.perform(post("/api/v1/orders/checkout")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andReturn();

        CheckoutResponse orderResp = objectMapper.readValue(checkoutRes.getResponse().getContentAsString(), CheckoutResponse.class);
        Long orderId = orderResp.getOrderId();

        // 1. Retrieve JSON invoice
        mockMvc.perform(get("/api/v1/orders/" + orderId + "/invoice")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.invoiceNumber").isNotEmpty())
                .andExpect(jsonPath("$.items[0].taxComponentLabel").value("CGST + SGST"))
                .andExpect(jsonPath("$.cgstTotal").isNumber())
                .andExpect(jsonPath("$.sgstTotal").isNumber());

        // 2. Download PDF Invoice and verify bytes & headers
        MvcResult pdfRes = mockMvc.perform(get("/api/v1/orders/" + orderId + "/invoice/pdf")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("Content-Disposition", "inline; filename=\"Invoice-" + orderId + ".pdf\""))
                .andReturn();

        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertThat(pdfBytes).isNotEmpty();
        assertThat(new String(pdfBytes, 0, 4)).isEqualTo("%PDF");
    }

    @Test
    @DisplayName("Workflow F: Seller onboarding -> admin review -> approval -> seller marketplace access")
    void testWorkflowF_SellerOnboardingAdminReviewApprovalAccess() throws Exception {
        // 1. Register new seller user
        String newUsername = "new_dealer_" + System.currentTimeMillis();
        registerUser(newUsername, newUsername + "@dealer.com", "Kisan Krishi Kendra", "+9198220" + (10000 + (int)(Math.random() * 89999)));
        String newUserToken = obtainAccessToken(newUsername, "Pomegranate@2026");

        // 2. Submit seller application
        SellerApplicationRequest appReq = new SellerApplicationRequest();
        appReq.setBusinessName("Kisan Agro Services");
        appReq.setTradeLicenseNumber("TRD-" + System.currentTimeMillis());
        appReq.setGstin("27AAAAA0000A1Z5");
        appReq.setStoreAddress("Shop 4, Market Yard");
        appReq.setDistrict("Solapur");
        appReq.setTaluka("Madha");
        appReq.setPincode("413209");
        appReq.setLatitude(18.03);
        appReq.setLongitude(75.52);
        appReq.setSupportsDelivery(true);
        appReq.setDeliveryRadiusKm(25.0);

        MvcResult appRes = mockMvc.perform(post("/api/v1/sellers/apply")
                        .header("Authorization", "Bearer " + newUserToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(appReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Long appId = objectMapper.readTree(appRes.getResponse().getContentAsString()).get("id").asLong();

        // 3. Upload statutory trade license
        MockMultipartFile file = new MockMultipartFile("file", "license.pdf", "application/pdf", "%PDF-1.4 test license bytes".getBytes());
        mockMvc.perform(multipart("/api/v1/sellers/applications/" + appId + "/licenses")
                        .file(file)
                        .param("licenseType", LicenseType.PESTICIDE_RETAIL.name())
                        .param("licenseNumber", "LIC-MH-2026-" + appId)
                        .param("issuingAuthority", "Dept of Agriculture Maharashtra")
                        .param("validFrom", LocalDate.now().minusDays(30).toString())
                        .param("validUntil", LocalDate.now().plusYears(3).toString())
                        .header("Authorization", "Bearer " + newUserToken))
                .andExpect(status().isCreated());

        // 4. Admin reviews and approves application
        AdminReviewRequest reviewReq = new AdminReviewRequest();
        reviewReq.setDecision(ApplicationStatus.APPROVED);
        reviewReq.setAdminNotes("All licenses and premises verified.");

        mockMvc.perform(patch("/api/v1/admin/seller-applications/" + appId + "/review")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reviewReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationStatus").value("APPROVED"));

        // 5. New seller accesses seller profile
        mockMvc.perform(get("/api/v1/seller/profile")
                        .header("Authorization", "Bearer " + newUserToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    @DisplayName("Workflow G: Seller suspension -> access restrictions -> administrator reactivation")
    void testWorkflowG_SellerSuspensionAccessRestrictionsReactivation() throws Exception {
        // 1. Admin suspends active seller
        UpdateSellerStatusRequest suspendReq = new UpdateSellerStatusRequest();
        suspendReq.setActive(false);

        mockMvc.perform(patch("/api/v1/admin/sellers/" + seller.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(suspendReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // 2. Suspended seller attempts to access profile -> 403 Forbidden
        mockMvc.perform(get("/api/v1/seller/profile")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isForbidden());

        // 3. Admin reactivates seller
        UpdateSellerStatusRequest activateReq = new UpdateSellerStatusRequest();
        activateReq.setActive(true);

        mockMvc.perform(patch("/api/v1/admin/sellers/" + seller.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(activateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        // 4. Seller access restored
        mockMvc.perform(get("/api/v1/seller/profile")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
    }

    private Quotation createSubmittedQuotationHelper() throws Exception {
        TreatmentRequest tr = new TreatmentRequest();
        tr.setFarmerUser(farmerUser);
        tr.setRequiredCategory(category);
        tr.setCropStage("FRUIT_DEVELOPMENT");
        tr.setOrchardAreaAcres(5.0);
        tr.setTargetDiseaseKey("BACTERIAL_BLIGHT");
        tr.setProblemDescription("Bacterial blight test");
        tr.setQuantityNeeded("5 packs");
        tr.setPreferredFulfillmentMode(FulfillmentMode.DELIVERY);
        tr.setDeliveryDistrict("Solapur");
        tr.setDeliveryTaluka("Pandharpur");
        tr.setDeliveryPincode("413304");
        tr.setDeliveryStateCode("27");
        tr.setUrgencyLevel(UrgencyLevel.HIGH);
        tr.setStatus(TreatmentRequestStatus.CONSENT_GRANTED);
        tr = treatmentRequestRepository.save(tr);

        TreatmentRequestSellerMatch match = new TreatmentRequestSellerMatch();
        match.setTreatmentRequest(tr);
        match.setSeller(seller);
        match.setMatchedCategory(category);
        match.setDistanceKm(5.0);
        match.setMatchStatus(SellerMatchStatus.INTERESTED);
        match.setSellerRespondedAt(java.time.Instant.now());
        matchRepository.save(match);

        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(tr.getId());
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Test helper quotation");

        AddLineItemRequest itemReq = new AddLineItemRequest(
                inventory.getId(),
                product.getId(),
                2,
                BigDecimal.valueOf(400.00),
                "380899",
                "Direct batch supply"
        );
        draftReq.setItems(List.of(itemReq));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDTO = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);
        mockMvc.perform(post("/api/v1/quotations/seller/" + qDTO.getId() + "/submit")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk());

        // Accept revision 1
        mockMvc.perform(post("/api/v1/quotations/farmer/" + qDTO.getId() + "/accept")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AcceptRevisionRequest(1))))
                .andExpect(status().isOk());

        return quotationRepository.findById(qDTO.getId()).orElseThrow();
    }

    private String calculateHmac(String data, String secret) throws Exception {
        Mac sha256Hmac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        sha256Hmac.init(secretKey);
        byte[] hashBytes = sha256Hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hashBytes);
    }
}
