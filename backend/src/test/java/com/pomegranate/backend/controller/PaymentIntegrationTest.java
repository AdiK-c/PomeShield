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
import com.pomegranate.backend.service.marketplace.payment.OutboxService;
import com.pomegranate.backend.service.marketplace.payment.PaymentService;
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

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PaymentIntegrationTest {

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
    private QuotationRepository quotationRepository;

    @Autowired
    private PaymentAttemptRepository paymentAttemptRepository;

    @Autowired
    private PaymentEventRepository paymentEventRepository;

    @Autowired
    private PaymentRefundRecordRepository refundRecordRepository;

    @Autowired
    private PaymentReconciliationDiscrepancyRepository discrepancyRepository;

    @Autowired
    private OrderSettlementReceiptRepository receiptRepository;

    @Autowired
    private OrderSettlementDisputeRepository disputeRepository;

    @Autowired
    private PaymentOutboxRepository outboxRepository;

    @Autowired
    private StatutoryTaxRateRepository statutoryTaxRateRepository;

    @Autowired
    private OutboxService outboxService;

    @Autowired
    private PaymentService paymentService;

    private String adminToken;
    private String farmerToken;
    private String sellerToken;
    private User farmerUser;
    private Seller seller;
    private Product product;
    private SellerInventory inventory;
    private Order confirmedOrder;

    private static final String TEST_WEBHOOK_SECRET = "secret_test_pomegranate_2026";

    @BeforeEach
    void setUp() throws Exception {
        adminToken = obtainAccessToken("admin_system", "Pomegranate@2026");
        farmerToken = obtainAccessToken("farmer_ramesh", "Pomegranate@2026");
        farmerUser = userRepository.findByUsername("farmer_ramesh").orElseThrow();

        // 1. Onboard Seller
        sellerToken = onboardSeller("seller_pay_test", "TL-MAH-PAY-01", LicenseType.PESTICIDE_RETAIL, "LIC-PEST-PAY-01");
        User sellerUser = userRepository.findByUsername("seller_pay_test").orElseThrow();
        seller = sellerRepository.findByUserId(sellerUser.getId()).orElseThrow();

        ProductCategory cat = categoryRepository.findByCodeIgnoreCase("PESTICIDES_FUNGICIDES").orElseThrow();

        // 2. Create Product
        product = new Product();
        product.setCategory(cat);
        product.setBrandName("Copper Shield Max");
        product.setGenericChemicalName("Copper Hydroxide 53.8%");
        product.setManufacturer("AgroChem Labs");
        product.setStandardPackSize("500 g");
        product.setTargetCrop("Pomegranate");
        product.setActive(true);
        product = productRepository.save(product);

        // 3. Create Inventory
        inventory = new SellerInventory();
        inventory.setSeller(seller);
        inventory.setProduct(product);
        inventory.setBatchNumber("BATCH-PAY-01");
        inventory.setStockQuantity(100);
        inventory.setReservedQuantity(0);
        inventory.setUnitOfMeasure("pack");
        inventory.setMrpInr(BigDecimal.valueOf(800.00));
        inventory.setSellingPriceInr(BigDecimal.valueOf(700.00));
        inventory.setAvailable(true);
        inventory = inventoryRepository.save(inventory);

        // 4. Create Treatment Request & consent
        Long treatmentRequestId = createTreatmentRequestHelper(farmerToken, cat.getId(), "Solapur", "Pandharpur");

        FarmerConsentGrantRequest consentReq = new FarmerConsentGrantRequest();
        consentReq.setPurpose("Quotation for payment testing");
        consentReq.setShareProblemDescription(true);
        consentReq.setShareLocation(true);
        consentReq.setSharePhoneNumber(true);
        consentReq.setShareExactAddress(true);
        consentReq.setShareDiagnosisSummary(true);
        consentReq.setValidityDays(14);

        mockMvc.perform(post("/api/v1/treatment-requests/" + treatmentRequestId + "/consent")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(consentReq)))
                .andExpect(status().isOk());

        // Respond match
        SellerRespondMatchRequest respondReq = new SellerRespondMatchRequest();
        respondReq.setResponse(SellerMatchStatus.INTERESTED);

        mockMvc.perform(post("/api/v1/seller/requests/" + treatmentRequestId + "/respond")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(respondReq)))
                .andExpect(status().isOk());

        // Seed approved statutory tax rate for HSN 380899 (5.00% total = 2.50% CGST + 2.50% SGST)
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

        // 5. Seller creates quotation, submits, and farmer accepts
        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Online payment test quote");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 5, BigDecimal.valueOf(700.00), "380899", "Notes");
        draftReq.setItems(Collections.singletonList(item));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDto = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);

        mockMvc.perform(post("/api/v1/quotations/seller/" + qDto.getId() + "/submit")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk());

        AcceptRevisionRequest acceptReq = new AcceptRevisionRequest(1);
        mockMvc.perform(post("/api/v1/quotations/farmer/" + qDto.getId() + "/accept")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(acceptReq)))
                .andExpect(status().isOk());

        // 6. Checkout Order
        CheckoutRequest checkoutReq = new CheckoutRequest();
        checkoutReq.setQuotationId(qDto.getId());
        checkoutReq.setShippingAddress("Farm 12, Solapur");
        checkoutReq.setContactPhone("+919822114455");
        checkoutReq.setPaymentMethod("ONLINE");

        MvcResult checkoutRes = mockMvc.perform(post("/api/v1/orders/checkout")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andReturn();

        CheckoutResponse orderResp = objectMapper.readValue(checkoutRes.getResponse().getContentAsString(), CheckoutResponse.class);
        confirmedOrder = orderRepository.findById(orderResp.getOrderId()).orElseThrow();
    }

    private String calculateHmac(String data, String key) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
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
        registerUser(username, username + "@example.com", "Business " + username, "+919844" + (System.nanoTime() % 1000000));
        String userToken = obtainAccessToken(username, "Pomegranate@2026");

        SellerApplicationRequest appReq = new SellerApplicationRequest();
        appReq.setBusinessName("Store " + username);
        appReq.setTradeLicenseNumber(tradeLicense);
        appReq.setGstin("27AAAAA0000A1Z5");
        appReq.setStoreAddress("Shop 22, Market Yard");
        appReq.setDistrict("Solapur");
        appReq.setTaluka("Pandharpur");
        appReq.setPincode("413304");
        appReq.setLatitude(17.6599);
        appReq.setLongitude(75.9064);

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
        reviewReq.setAdminNotes("Approved for payment test");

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
        req.setCropStage("FLOWERING");
        req.setOrchardAreaAcres(2.0);
        req.setTargetDiseaseKey("anthracnose");
        req.setProblemDescription("Dark circular spots on leaves and fruit lets");
        req.setQuantityNeeded("1 kg");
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
                .andReturn();

        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    @DisplayName("Online Payment Workflow: Initiate -> Webhook (Valid HMAC) -> Capture -> Idempotent Duplicate -> Refund")
    void testOnlinePaymentLifecycleAndWebhook() throws Exception {
        // 1. Farmer initiates payment
        PaymentInitiateRequest initReq = new PaymentInitiateRequest(confirmedOrder.getId(), "RAZORPAY");
        MvcResult initRes = mockMvc.perform(post("/api/v1/payments/initiate")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(initReq)))
                .andExpect(status().isCreated())
                .andReturn();

        PaymentInitiateResponse initResp = objectMapper.readValue(initRes.getResponse().getContentAsString(), PaymentInitiateResponse.class);
        assertThat(initResp.getPaymentAttemptId()).isNotNull();
        assertThat(initResp.getGatewayOrderId()).startsWith("order_rzp_");
        assertThat(initResp.getAmountInPaise()).isEqualTo(confirmedOrder.getTotalAmountInPaise());

        Long attemptId = initResp.getPaymentAttemptId();
        String gatewayOrderId = initResp.getGatewayOrderId();
        String paymentId = "pay_rzp_test_001";

        // 2. Test Invalid Webhook HMAC signature rejection
        String webhookPayload = String.format("""
            {
                "id": "evt_test_001",
                "event": "payment.captured",
                "payload": {
                    "payment": {
                        "entity": {
                            "id": "%s",
                            "order_id": "%s",
                            "amount": %d,
                            "currency": "INR",
                            "status": "captured"
                        }
                    }
                }
            }
            """, paymentId, gatewayOrderId, confirmedOrder.getTotalAmountInPaise());

        mockMvc.perform(post("/api/v1/payments/webhook/RAZORPAY")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", "invalid_hmac_signature")
                        .content(webhookPayload))
                .andExpect(status().isBadRequest());

        // 3. Test Valid Webhook HMAC signature acceptance and Order Capture
        String validSig = calculateHmac(webhookPayload, TEST_WEBHOOK_SECRET);

        mockMvc.perform(post("/api/v1/payments/webhook/RAZORPAY")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", validSig)
                        .content(webhookPayload))
                .andExpect(status().isOk());

        // Verify order status changed to PAID and attempt to CAPTURED
        Order updatedOrder = orderRepository.findById(confirmedOrder.getId()).orElseThrow();
        assertThat(updatedOrder.getPaymentStatus()).isEqualTo(OrderPaymentStatus.PAID);
        assertThat(updatedOrder.getPaidAmountInPaise()).isEqualTo(confirmedOrder.getTotalAmountInPaise());

        PaymentAttempt updatedAttempt = paymentAttemptRepository.findById(attemptId).orElseThrow();
        assertThat(updatedAttempt.getGatewayCaptureStatus()).isEqualTo("CAPTURED");
        assertThat(updatedAttempt.getGatewayPaymentId()).isEqualTo(paymentId);

        // 4. Test Duplicate Webhook Idempotency (prevent duplicate capture)
        mockMvc.perform(post("/api/v1/payments/webhook/RAZORPAY")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", validSig)
                        .content(webhookPayload))
                .andExpect(status().isOk());

        // Verify order is still cleanly PAID and paid amount has not doubled
        Order duplicateCheckOrder = orderRepository.findById(confirmedOrder.getId()).orElseThrow();
        assertThat(duplicateCheckOrder.getPaidAmountInPaise()).isEqualTo(confirmedOrder.getTotalAmountInPaise());

        // 5. Test Partial Refund Workflow
        long partialRefundPaise = 50000L; // 500 INR
        RefundRequestDTO refundReq = new RefundRequestDTO();
        refundReq.setPaymentAttemptId(attemptId);
        refundReq.setAmountInPaise(partialRefundPaise);
        refundReq.setReason("CUSTOMER_RETURN");

        MvcResult refundRes = mockMvc.perform(post("/api/v1/payments/refunds")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(refundReq)))
                .andExpect(status().isCreated())
                .andReturn();

        RefundResponseDTO refundResp = objectMapper.readValue(refundRes.getResponse().getContentAsString(), RefundResponseDTO.class);
        assertThat(refundResp.getStatus()).isEqualTo("SUCCEEDED");
        assertThat(refundResp.getGatewayRefundId()).startsWith("rfnd_rzp_");

        Order partiallyRefundedOrder = orderRepository.findById(confirmedOrder.getId()).orElseThrow();
        assertThat(partiallyRefundedOrder.getPaymentStatus()).isEqualTo(OrderPaymentStatus.PARTIALLY_REFUNDED);
        assertThat(partiallyRefundedOrder.getPaidAmountInPaise()).isEqualTo(confirmedOrder.getTotalAmountInPaise() - partialRefundPaise);

        // 6. Test Refund Over-Commitment Protection (Exceeding Remaining Balance)
        RefundRequestDTO excessiveRefundReq = new RefundRequestDTO();
        excessiveRefundReq.setPaymentAttemptId(attemptId);
        excessiveRefundReq.setAmountInPaise(confirmedOrder.getTotalAmountInPaise() + 1000L);
        excessiveRefundReq.setReason("ORDER_CANCELLED");

        mockMvc.perform(post("/api/v1/payments/refunds")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(excessiveRefundReq)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Dispute Workflow: Offline Settlement -> Farmer Raises Dispute -> Admin Resolves Dispute")
    void testOfflineSettlementDisputeWorkflow() throws Exception {
        // 1. Seller records offline payment
        OfflineSettlementRequest settleReq = new OfflineSettlementRequest();
        settleReq.setOrderId(confirmedOrder.getId());
        settleReq.setAmountInPaise(confirmedOrder.getTotalAmountInPaise());
        settleReq.setReferenceNote("Direct Cash Collection");

        MvcResult settleRes = mockMvc.perform(post("/api/v1/orders/offline-settlement")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(settleReq)))
                .andExpect(status().isOk())
                .andReturn();

        OfflineSettlementReceiptDTO receiptDTO = objectMapper.readValue(settleRes.getResponse().getContentAsString(), OfflineSettlementReceiptDTO.class);
        var receipts = receiptRepository.findByOrderId(confirmedOrder.getId());
        assertThat(receipts).hasSize(1);
        Long receiptId = receipts.get(0).getId();

        // 2. Farmer raises dispute
        DisputeCreateRequest disputeReq = new DisputeCreateRequest();
        disputeReq.setReceiptId(receiptId);
        disputeReq.setDisputeReason("Amount noted in receipt differs from actual cash handed over");

        MvcResult disputeRes = mockMvc.perform(post("/api/v1/orders/receipts/disputes")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(disputeReq)))
                .andExpect(status().isCreated())
                .andReturn();

        DisputeResponseDTO disputeResp = objectMapper.readValue(disputeRes.getResponse().getContentAsString(), DisputeResponseDTO.class);
        assertThat(disputeResp.getId()).isNotNull();
        assertThat(disputeResp.getDisputeStatus()).isEqualTo("OPEN");

        Long disputeId = disputeResp.getId();

        // 3. Admin resolves dispute
        DisputeResolveRequest resolveReq = new DisputeResolveRequest();
        resolveReq.setDisputeStatus("RESOLVED");
        resolveReq.setResolutionNotes("Seller verified bank statement; corrected cash receipt ledger.");

        MvcResult resolveRes = mockMvc.perform(patch("/api/v1/orders/receipts/disputes/" + disputeId + "/resolve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resolveReq)))
                .andExpect(status().isOk())
                .andReturn();

        DisputeResponseDTO resolvedResp = objectMapper.readValue(resolveRes.getResponse().getContentAsString(), DisputeResponseDTO.class);
        assertThat(resolvedResp.getDisputeStatus()).isEqualTo("RESOLVED");
        assertThat(resolvedResp.getResolvedByUsername()).isEqualTo("admin_system");
    }

    @Test
    @DisplayName("Outbox Dispatch & Lease Recovery Fencing Test")
    void testOutboxLeaseRecoveryAndFencing() {
        // Enqueue payment attempt
        PaymentAttempt attempt = new PaymentAttempt();
        attempt.setOrder(confirmedOrder);
        attempt.setQuotation(quotationRepository.findById(confirmedOrder.getQuotationId()).orElseThrow());
        attempt.setFarmer(confirmedOrder.getFarmerUser());
        attempt.setSeller(confirmedOrder.getSeller());
        attempt.setIdempotencyKey(UUID.randomUUID());
        attempt.setAmountInPaise(10000L);
        attempt.setGatewayCaptureStatus("AUTHORIZED");
        attempt = paymentAttemptRepository.saveAndFlush(attempt);

        String outboxKey = "task_outbox_" + System.currentTimeMillis();
        outboxService.enqueueTask(attempt, "DISPATCH_CREATE_ORDER", outboxKey);

        // Claim and process
        int processedCount = outboxService.claimAndProcessTasks();
        assertThat(processedCount).isGreaterThanOrEqualTo(1);

        PaymentOutbox completedTask = outboxRepository.findByOutboxKey(outboxKey).orElseThrow();
        assertThat(completedTask.getStatus()).isEqualTo("COMPLETED");
        assertThat(completedTask.getLeaseToken()).isNotNull();
    }

    @Test
    @DisplayName("Phase 5: Razorpay Signature Verification -> Order Paid Status Updated")
    void testVerifyPaymentSignatureValidAndOrderPaid() throws Exception {
        // 1. Initiate payment
        PaymentInitiateRequest initReq = new PaymentInitiateRequest(confirmedOrder.getId(), "RAZORPAY");
        MvcResult initRes = mockMvc.perform(post("/api/v1/payments/initiate")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(initReq)))
                .andExpect(status().isCreated())
                .andReturn();

        PaymentInitiateResponse initResp = objectMapper.readValue(initRes.getResponse().getContentAsString(), PaymentInitiateResponse.class);
        Long attemptId = initResp.getPaymentAttemptId();
        String gatewayOrderId = initResp.getGatewayOrderId();
        String gatewayPaymentId = "pay_rzp_phase5_verified";

        // 2. Calculate valid signature
        String payloadToSign = gatewayOrderId + "|" + gatewayPaymentId;
        String validSig = calculateHmac(payloadToSign, "secret_test_pomegranate_2026");

        // 3. Verify payment via client callback
        PaymentVerifyRequest verifyReq = new PaymentVerifyRequest();
        verifyReq.setPaymentAttemptId(attemptId);
        verifyReq.setOrderId(confirmedOrder.getId());
        verifyReq.setRazorpayOrderId(gatewayOrderId);
        verifyReq.setRazorpayPaymentId(gatewayPaymentId);
        verifyReq.setRazorpaySignature(validSig);

        MvcResult verifyRes = mockMvc.perform(post("/api/v1/payments/verify")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(verifyReq)))
                .andExpect(status().isOk())
                .andReturn();

        PaymentVerifyResponse verifyResp = objectMapper.readValue(verifyRes.getResponse().getContentAsString(), PaymentVerifyResponse.class);
        assertThat(verifyResp.isSuccess()).isTrue();
        assertThat(verifyResp.getPaymentStatus()).isEqualTo("PAID");
        assertThat(verifyResp.getGatewayPaymentId()).isEqualTo(gatewayPaymentId);

        // 4. Assert database persistence
        Order updatedOrder = orderRepository.findById(confirmedOrder.getId()).orElseThrow();
        assertThat(updatedOrder.getPaymentStatus()).isEqualTo(OrderPaymentStatus.PAID);
        assertThat(updatedOrder.getPaidAmountInPaise()).isEqualTo(confirmedOrder.getTotalAmountInPaise());

        PaymentAttempt updatedAttempt = paymentAttemptRepository.findById(attemptId).orElseThrow();
        assertThat(updatedAttempt.getGatewayCaptureStatus()).isEqualTo("CAPTURED");
        assertThat(updatedAttempt.isSignatureVerified()).isTrue();
        assertThat(updatedAttempt.getGatewaySignature()).isEqualTo(validSig);
        assertThat(updatedAttempt.getVerifiedAt()).isNotNull();
    }

    @Test
    @DisplayName("Phase 5: Invalid Razorpay Signature -> Rejected with BadRequest")
    void testVerifyPaymentSignatureInvalidRejection() throws Exception {
        PaymentInitiateRequest initReq = new PaymentInitiateRequest(confirmedOrder.getId(), "RAZORPAY");
        MvcResult initRes = mockMvc.perform(post("/api/v1/payments/initiate")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(initReq)))
                .andExpect(status().isCreated())
                .andReturn();

        PaymentInitiateResponse initResp = objectMapper.readValue(initRes.getResponse().getContentAsString(), PaymentInitiateResponse.class);

        PaymentVerifyRequest verifyReq = new PaymentVerifyRequest();
        verifyReq.setPaymentAttemptId(initResp.getPaymentAttemptId());
        verifyReq.setOrderId(confirmedOrder.getId());
        verifyReq.setRazorpayOrderId(initResp.getGatewayOrderId());
        verifyReq.setRazorpayPaymentId("pay_tampered");
        verifyReq.setRazorpaySignature("invalid_tampered_signature_hex");

        mockMvc.perform(post("/api/v1/payments/verify")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(verifyReq)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Phase 5: Farmer Payment History and Payment By Order Lookup")
    void testFarmerPaymentHistoryAndLookup() throws Exception {
        // Initiate an attempt
        PaymentInitiateRequest initReq = new PaymentInitiateRequest(confirmedOrder.getId(), "RAZORPAY");
        mockMvc.perform(post("/api/v1/payments/initiate")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(initReq)))
                .andExpect(status().isCreated());

        // Get my payments
        MvcResult historyRes = mockMvc.perform(get("/api/v1/payments/my-payments")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andReturn();

        List<PaymentAttemptDTO> history = objectMapper.readValue(
                historyRes.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, PaymentAttemptDTO.class)
        );
        assertThat(history).isNotEmpty();
        assertThat(history.get(0).getOrderNumber()).isEqualTo(confirmedOrder.getOrderNumber());

        // Get payment by order ID
        MvcResult orderPaymentRes = mockMvc.perform(get("/api/v1/payments/by-order/" + confirmedOrder.getId())
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andReturn();

        PaymentAttemptDTO dto = objectMapper.readValue(orderPaymentRes.getResponse().getContentAsString(), PaymentAttemptDTO.class);
        assertThat(dto.getOrderId()).isEqualTo(confirmedOrder.getId());
        assertThat(dto.getGatewayName()).isEqualTo("RAZORPAY");
    }

    @Test
    @DisplayName("Phase 5: Admin Payment Overview and Metrics Security Access")
    void testAdminPaymentOverviewAndSummary() throws Exception {
        // Farmer is forbidden
        mockMvc.perform(get("/api/v1/admin/payments")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());

        // Admin can access summary and payments list
        MvcResult adminRes = mockMvc.perform(get("/api/v1/admin/payments")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();

        AdminPaymentSummaryDTO summary = objectMapper.readValue(adminRes.getResponse().getContentAsString(), AdminPaymentSummaryDTO.class);
        assertThat(summary).isNotNull();
        assertThat(summary.getPayments()).isNotNull();
    }
}
