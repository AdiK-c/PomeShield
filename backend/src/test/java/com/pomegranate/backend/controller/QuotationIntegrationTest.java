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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class QuotationIntegrationTest {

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
    private TreatmentRequestSellerMatchRepository matchRepository;

    @Autowired
    private TreatmentRequestRepository treatmentRequestRepository;

    @Autowired
    private QuotationRepository quotationRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private QuotationRevisionItemRepository quotationRevisionItemRepository;

    @Autowired
    private InventoryReservationRepository reservationRepository;

    @Autowired
    private StatutoryTaxRateRepository statutoryTaxRateRepository;

    private String adminToken;
    private String farmerToken;
    private String sellerToken;
    private User farmerUser;
    private Seller seller;
    private Product product;
    private SellerInventory inventory;
    private Long treatmentRequestId;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = obtainAccessToken("admin_system", "Pomegranate@2026");
        farmerToken = obtainAccessToken("farmer_ramesh", "Pomegranate@2026");
        farmerUser = userRepository.findByUsername("farmer_ramesh").orElseThrow();

        // 1. Onboard Seller
        sellerToken = onboardSeller("seller_krishi_v6", "TL-MAH-P6-001", LicenseType.PESTICIDE_RETAIL, "LIC-PEST-P6-001");
        User sellerUser = userRepository.findByUsername("seller_krishi_v6").orElseThrow();
        seller = sellerRepository.findByUserId(sellerUser.getId()).orElseThrow();

        ProductCategory cat = categoryRepository.findByCodeIgnoreCase("PESTICIDES_FUNGICIDES").orElseThrow();

        // 2. Create Product
        product = new Product();
        product.setCategory(cat);
        product.setBrandName("AgroShield V6");
        product.setGenericChemicalName("Copper Sulphate + Lime 1%");
        product.setManufacturer("AgroChem Ltd");
        product.setStandardPackSize("1 kg");
        product.setTargetCrop("Pomegranate");
        product.setActive(true);
        product = productRepository.save(product);

        // 3. Create Seller Inventory with stock 50
        inventory = new SellerInventory();
        inventory.setSeller(seller);
        inventory.setProduct(product);
        inventory.setBatchNumber("BATCH-V6-001");
        inventory.setStockQuantity(50);
        inventory.setReservedQuantity(0);
        inventory.setUnitOfMeasure("kg");
        inventory.setMrpInr(BigDecimal.valueOf(500.00));
        inventory.setSellingPriceInr(BigDecimal.valueOf(450.00));
        inventory.setAvailable(true);
        inventory = inventoryRepository.save(inventory);

        // 4. Create Treatment Request
        treatmentRequestId = createTreatmentRequestHelper(farmerToken, cat.getId(), "Solapur", "Pandharpur");

        // 5. Farmer grants consent to matched seller
        FarmerConsentGrantRequest consentReq = new FarmerConsentGrantRequest();
        consentReq.setPurpose("Quotation & order placement");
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

        // 6. Seller accepts the match
        SellerRespondMatchRequest respondReq = new SellerRespondMatchRequest();
        respondReq.setResponse(SellerMatchStatus.INTERESTED);

        mockMvc.perform(post("/api/v1/seller/requests/" + treatmentRequestId + "/respond")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(respondReq)))
                .andExpect(status().isOk());

        // 7. Seed active approved statutory tax rate for HSN 380899 (5.00% total = 2.50% CGST + 2.50% SGST)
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
        registerUser(username, username + "@example.com", "Business " + username, "+919833" + (System.nanoTime() % 1000000));
        String userToken = obtainAccessToken(username, "Pomegranate@2026");

        SellerApplicationRequest appReq = new SellerApplicationRequest();
        appReq.setBusinessName("Store " + username);
        appReq.setTradeLicenseNumber(tradeLicense);
        appReq.setGstin("27AAAAA0000A1Z5");
        appReq.setStoreAddress("Shop 10, Agri Market, Solapur");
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
                .andReturn();

        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    @DisplayName("Complete Phase 5 Quotation Lifecycle: Draft -> Revision -> Submit -> Accept -> Checkout -> Offline Settlement")
    void testCompleteQuotationLifecycle() throws Exception {
        // 1. Seller creates Draft Quotation
        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Initial seasonal offer");
        AddLineItemRequest item1 = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(450.00), "380899", "Standard delivery");
        draftReq.setItems(Collections.singletonList(item1));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO quotationDTO = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);
        assertThat(quotationDTO.getId()).isNotNull();
        assertThat(quotationDTO.getStatus()).isEqualTo(QuotationStatus.DRAFT);
        assertThat(quotationDTO.getCurrentRevision().getRevisionNumber()).isEqualTo(1);
        assertThat(quotationDTO.getCurrentRevision().getItems()).hasSize(1);

        Long quotationId = quotationDTO.getId();

        // 2. Seller appends Revision 2 with discount price
        AppendRevisionRequest revReq = new AppendRevisionRequest();
        revReq.setNotes("Revised discount for bulk purchase");
        AddLineItemRequest item2 = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(420.00), "380899", "Discounted rate");
        revReq.setItems(Collections.singletonList(item2));

        MvcResult revRes = mockMvc.perform(post("/api/v1/quotations/seller/" + quotationId + "/revisions")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(revReq)))
                .andExpect(status().isOk())
                .andReturn();

        QuotationDTO revDTO = objectMapper.readValue(revRes.getResponse().getContentAsString(), QuotationDTO.class);
        assertThat(revDTO.getAllRevisions()).hasSize(2);
        assertThat(revDTO.getCurrentRevision().getRevisionNumber()).isEqualTo(2);

        // 3. Seller submits Quotation
        mockMvc.perform(post("/api/v1/quotations/seller/" + quotationId + "/submit")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk());

        // 4. Farmer accepts Revision 2
        AcceptRevisionRequest acceptReq = new AcceptRevisionRequest(2);
        MvcResult acceptRes = mockMvc.perform(post("/api/v1/quotations/farmer/" + quotationId + "/accept")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(acceptReq)))
                .andExpect(status().isOk())
                .andReturn();

        QuotationDTO acceptedDTO = objectMapper.readValue(acceptRes.getResponse().getContentAsString(), QuotationDTO.class);
        assertThat(acceptedDTO.getStatus()).isEqualTo(QuotationStatus.ACCEPTED);
        assertThat(acceptedDTO.getAcceptedRevisionNumber()).isEqualTo(2);

        // Verify inventory reservation
        SellerInventory updatedInv = inventoryRepository.findById(inventory.getId()).orElseThrow();
        assertThat(updatedInv.getReservedQuantity()).isEqualTo(10);
        assertThat(updatedInv.getStockQuantity()).isEqualTo(50); // Stock still 50, reserved 10

        var reservations = reservationRepository.findByQuotationIdAndRevisionNumberAndStatus(quotationId, 2, ReservationStatus.ACTIVE);
        assertThat(reservations).hasSize(1);
        assertThat(reservations.get(0).getReservedQuantity()).isEqualTo(10);

        // 5. Farmer checks out Order
        CheckoutRequest checkoutReq = new CheckoutRequest();
        checkoutReq.setQuotationId(quotationId);
        checkoutReq.setShippingAddress("Plot 42, Pomegranate Orchard, Solapur");
        checkoutReq.setContactPhone("+919822114455");
        checkoutReq.setPaymentMethod("OFFLINE_CASH_ON_DELIVERY");

        MvcResult checkoutRes = mockMvc.perform(post("/api/v1/orders/checkout")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andReturn();

        CheckoutResponse orderResponse = objectMapper.readValue(checkoutRes.getResponse().getContentAsString(), CheckoutResponse.class);
        assertThat(orderResponse.getOrderId()).isNotNull();
        assertThat(orderResponse.getOrderNumber()).startsWith("ORD-");
        assertThat(orderResponse.getPaymentStatus()).isEqualTo(OrderPaymentStatus.PENDING);
        assertThat(orderResponse.getFulfillmentStatus()).isEqualTo(OrderFulfillmentStatus.CREATED);

        // Verify physical stock deduction after order creation
        SellerInventory postOrderInv = inventoryRepository.findById(inventory.getId()).orElseThrow();
        assertThat(postOrderInv.getStockQuantity()).isEqualTo(40); // 50 - 10 = 40
        assertThat(postOrderInv.getReservedQuantity()).isEqualTo(0);  // 10 - 10 = 0

        // Verify reservation converted
        var convertedRes = reservationRepository.findByQuotationId(quotationId);
        assertThat(convertedRes.get(0).getStatus()).isEqualTo(ReservationStatus.CONVERTED_TO_ORDER);

        // 6. Seller records Offline Settlement
        OfflineSettlementRequest settleReq = new OfflineSettlementRequest();
        settleReq.setOrderId(orderResponse.getOrderId());
        settleReq.setAmountInPaise(orderResponse.getTotalAmountInPaise());
        settleReq.setReferenceNote("Cash collected on site");

        MvcResult settleRes = mockMvc.perform(post("/api/v1/orders/offline-settlement")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(settleReq)))
                .andExpect(status().isOk())
                .andReturn();

        OfflineSettlementReceiptDTO receiptDTO = objectMapper.readValue(settleRes.getResponse().getContentAsString(), OfflineSettlementReceiptDTO.class);
        assertThat(receiptDTO.getReceiptNumber()).startsWith("RCP-");
        assertThat(receiptDTO.getPaymentStatus()).isEqualTo(OrderPaymentStatus.OFFLINE_SETTLEMENT_CONFIRMED);
        assertThat(receiptDTO.getFulfillmentStatus()).isEqualTo(OrderFulfillmentStatus.CREATED); // Decoupled from fulfillment
    }

    @Test
    @DisplayName("Quotation Rejection When Tax Rate is Unavailable or Unapproved")
    void testQuotationRejectionWhenTaxUnverified() throws Exception {
        CreateQuotationDraftRequest unverifiedTaxDraft = new CreateQuotationDraftRequest();
        unverifiedTaxDraft.setTreatmentRequestId(treatmentRequestId);
        unverifiedTaxDraft.setFarmerUserId(farmerUser.getId());
        unverifiedTaxDraft.setNotes("Quote with unconfigured HSN");
        AddLineItemRequest itemUnverified = new AddLineItemRequest(inventory.getId(), product.getId(), 5, BigDecimal.valueOf(300.00), "999999", "Unverified HSN");
        unverifiedTaxDraft.setItems(Collections.singletonList(itemUnverified));

        mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(unverifiedTaxDraft)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Tax configuration unavailable")));
    }

    @Test
    @DisplayName("Quotation Calculation with Explicitly Approved 0% Tax Exemption")
    void testQuotationWithApprovedZeroTax() throws Exception {
        User adminUser = userRepository.findByUsername("admin_system").orElseThrow();
        StatutoryTaxRate zeroTax = new StatutoryTaxRate();
        zeroTax.setHsnCode("120999");
        zeroTax.setJurisdictionCode("DEFAULT");
        zeroTax.setCgstRate(BigDecimal.ZERO);
        zeroTax.setSgstRate(BigDecimal.ZERO);
        zeroTax.setIgstRate(BigDecimal.ZERO);
        zeroTax.setValidFrom(LocalDate.now().minusMonths(1));
        zeroTax.setValidTo(LocalDate.now().plusYears(1));
        zeroTax.setValidationSource("Statutory Agricultural Exemption Gazette #EXEMPT-001");
        zeroTax.setApprovedByUser(adminUser);
        zeroTax.setApprovedAt(java.time.Instant.now());
        zeroTax.setApprovalStatus(TaxApprovalStatus.ACTIVE);
        statutoryTaxRateRepository.save(zeroTax);

        CreateQuotationDraftRequest zeroTaxDraft = new CreateQuotationDraftRequest();
        zeroTaxDraft.setTreatmentRequestId(treatmentRequestId);
        zeroTaxDraft.setFarmerUserId(farmerUser.getId());
        zeroTaxDraft.setNotes("Approved 0% Tax Quote");
        AddLineItemRequest itemZeroTax = new AddLineItemRequest(inventory.getId(), product.getId(), 5, BigDecimal.valueOf(100.00), "120999", "Exempt item");
        zeroTaxDraft.setItems(Collections.singletonList(itemZeroTax));

        MvcResult result = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(zeroTaxDraft)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO dto = objectMapper.readValue(result.getResponse().getContentAsString(), QuotationDTO.class);
        assertThat(dto.getCurrentRevision().getTaxTotal()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(dto.getCurrentRevision().getItems().get(0).getTaxAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(dto.getCurrentRevision().getItems().get(0).getTaxRate()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Jurisdiction 1: Maharashtra Seller + Maharashtra Delivery applies CGST + SGST only")
    void test1_MaharashtraSellerAndMaharashtraDelivery_CGSTAndSGSTOnly() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("27AAAAA0000A1Z5");
        s.setGstStateCode("27");
        sellerRepository.save(s);

        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode("27");
        treatmentRequestRepository.save(tr);

        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Intra-state Maharashtra quote");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "380899", "Intra-state line");
        draftReq.setItems(Collections.singletonList(item));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDto = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);
        QuotationItemDTO lineItem = qDto.getCurrentRevision().getItems().get(0);

        assertThat(lineItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(lineItem.getSgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(lineItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getTaxComponentLabel()).isEqualTo("CGST + SGST");
        assertThat(lineItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(lineItem.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));
        assertThat(lineItem.getTaxJurisdiction()).isEqualTo("DEFAULT");
    }

    @Test
    @DisplayName("Jurisdiction 2: Maharashtra Seller + Karnataka Delivery applies IGST only")
    void test2_MaharashtraSellerAndKarnatakaDelivery_IGSTOnly() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("27AAAAA0000A1Z5");
        s.setGstStateCode("27");
        sellerRepository.save(s);

        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode("29");
        tr.setDeliveryPincode("590001");
        tr.setDeliveryDistrict("Belgaum");
        treatmentRequestRepository.save(tr);

        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Interstate MH to KA quote");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "380899", "Interstate line");
        draftReq.setItems(Collections.singletonList(item));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDto = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);
        QuotationItemDTO lineItem = qDto.getCurrentRevision().getItems().get(0);

        assertThat(lineItem.getIgstRate()).isEqualByComparingTo(BigDecimal.valueOf(5.00));
        assertThat(lineItem.getCgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getTaxComponentLabel()).isEqualTo("IGST");
        assertThat(lineItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(lineItem.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));

        tr.setDeliveryStateCode("27");
        tr.setDeliveryPincode("413304");
        tr.setDeliveryDistrict("Solapur");
        treatmentRequestRepository.save(tr);
    }

    @Test
    @DisplayName("Jurisdiction 3: Karnataka Seller + Karnataka Delivery applies CGST + SGST only")
    void test3_KarnatakaSellerAndKarnatakaDelivery_CGSTAndSGSTOnly() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("29BBBBB0000B1Z5");
        s.setGstStateCode("29");
        sellerRepository.save(s);

        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode("29");
        tr.setDeliveryPincode("590001");
        tr.setDeliveryDistrict("Belgaum");
        treatmentRequestRepository.save(tr);

        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Intra-state Karnataka quote");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "380899", "KA intra line");
        draftReq.setItems(Collections.singletonList(item));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDto = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);
        QuotationItemDTO lineItem = qDto.getCurrentRevision().getItems().get(0);

        assertThat(lineItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(lineItem.getSgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(lineItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(lineItem.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));

        s.setGstin("27AAAAA0000A1Z5");
        s.setGstStateCode("27");
        sellerRepository.save(s);
        tr.setDeliveryStateCode("27");
        tr.setDeliveryPincode("413304");
        tr.setDeliveryDistrict("Solapur");
        treatmentRequestRepository.save(tr);
    }

    @Test
    @DisplayName("Jurisdiction 4: Karnataka Seller + Maharashtra Delivery applies IGST only")
    void test4_KarnatakaSellerAndMaharashtraDelivery_IGSTOnly() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("29BBBBB0000B1Z5");
        s.setGstStateCode("29");
        sellerRepository.save(s);

        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode("27");
        treatmentRequestRepository.save(tr);

        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Interstate KA to MH quote");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "380899", "Interstate line");
        draftReq.setItems(Collections.singletonList(item));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDto = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);
        QuotationItemDTO lineItem = qDto.getCurrentRevision().getItems().get(0);

        assertThat(lineItem.getIgstRate()).isEqualByComparingTo(BigDecimal.valueOf(5.00));
        assertThat(lineItem.getCgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getTaxComponentLabel()).isEqualTo("IGST");
        assertThat(lineItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(lineItem.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));

        s.setGstin("27AAAAA0000A1Z5");
        s.setGstStateCode("27");
        sellerRepository.save(s);
    }

    @Test
    @DisplayName("Jurisdiction 5: Missing Delivery State Code rejects quotation submission")
    void test5_MissingDeliveryState_QuotationRejected() throws Exception {
        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode(null);
        treatmentRequestRepository.save(tr);

        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Missing delivery state quote");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "380899", "Line item");
        draftReq.setItems(Collections.singletonList(item));

        mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Missing delivery state")));

        tr.setDeliveryStateCode("27");
        treatmentRequestRepository.save(tr);
    }

    @Test
    @DisplayName("Jurisdiction 6: Invalid or unverified seller GST state rejects quotation submission")
    void test6_InvalidOrUnverifiedSellerGSTState_QuotationRejected() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("INVALID_GSTIN");
        s.setGstStateCode(null);
        sellerRepository.save(s);

        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Invalid seller GSTIN quote");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "380899", "Line item");
        draftReq.setItems(Collections.singletonList(item));

        mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Invalid or unverified seller GST state")));

        s.setGstin("27AAAAA0000A1Z5");
        s.setGstStateCode("27");
        sellerRepository.save(s);
    }

    @Test
    @DisplayName("Jurisdiction 7: Missing approved tax configuration rejects quotation submission")
    void test7_MissingApprovedTaxConfiguration_QuotationRejected() throws Exception {
        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Missing tax config quote");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "999999", "Unseeded HSN");
        draftReq.setItems(Collections.singletonList(item));

        mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Tax configuration unavailable")));
    }

    @Test
    @DisplayName("Jurisdiction 8: Explicitly approved zero-rate configuration correctly accepted")
    void test8_ExplicitlyApprovedZeroRateConfiguration_CorrectlyAccepted() throws Exception {
        User adminUser = userRepository.findByUsername("admin_system").orElseThrow();
        StatutoryTaxRate zeroRate = new StatutoryTaxRate();
        zeroRate.setHsnCode("081090");
        zeroRate.setJurisdictionCode("DEFAULT");
        zeroRate.setCgstRate(BigDecimal.ZERO);
        zeroRate.setSgstRate(BigDecimal.ZERO);
        zeroRate.setIgstRate(BigDecimal.ZERO);
        zeroRate.setValidFrom(LocalDate.now().minusMonths(1));
        zeroRate.setValidTo(LocalDate.now().plusYears(1));
        zeroRate.setValidationSource("Statutory Agricultural Exemption Schedule - Fresh Pomegranates");
        zeroRate.setApprovedByUser(adminUser);
        zeroRate.setApprovedAt(java.time.Instant.now());
        zeroRate.setApprovalStatus(TaxApprovalStatus.ACTIVE);
        statutoryTaxRateRepository.save(zeroRate);

        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Zero-rate agricultural supply quote");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "081090", "Zero-rated produce");
        draftReq.setItems(Collections.singletonList(item));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDto = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);
        QuotationItemDTO lineItem = qDto.getCurrentRevision().getItems().get(0);

        assertThat(lineItem.getCgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4000.00));
    }

    @Test
    @DisplayName("Jurisdiction 9: Client tax manipulation attempts ignored in favour of trusted server data")
    void test9_ClientAttemptsToManipulateTaxRatesOrDeliveryState_IgnoredInFavourOfServerData() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("27AAAAA0000A1Z5");
        s.setGstStateCode("27");
        sellerRepository.save(s);

        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode("27");
        treatmentRequestRepository.save(tr);

        // Client payload cannot supply tax rates; even if extra attributes exist, server calculates strictly from approved config
        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Tamper attempt");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "380899", "Tamper test line");
        draftReq.setItems(Collections.singletonList(item));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDto = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);
        QuotationItemDTO lineItem = qDto.getCurrentRevision().getItems().get(0);

        // Must strictly use server-side configuration: 2.50% CGST + 2.50% SGST
        assertThat(lineItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(lineItem.getSgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(lineItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
    }

    @Test
    @DisplayName("Payment Method Boundary: Offline Settlement Rejects Online Payment Method")
    void testOfflineSettlementRejectsOnlinePaymentMethod() throws Exception {
        OfflineSettlementRequest settleReq = new OfflineSettlementRequest();
        settleReq.setOrderId(999L);
        settleReq.setAmountInPaise(50000L);
        settleReq.setSettlementType("ONLINE_GATEWAY"); // Invalid crossing

        mockMvc.perform(post("/api/v1/orders/offline-settlement")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(settleReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Invalid settlement type")));
    }

    @Test
    @DisplayName("Payment Method Boundary: Payment Attempts Reject Offline Payment Method")
    void testPaymentAttemptsRejectOfflinePaymentMethod() throws Exception {
        PaymentInitiateRequest initReq = new PaymentInitiateRequest(999L, "RAZORPAY", "OFFLINE_CASH_ON_DELIVERY");

        mockMvc.perform(post("/api/v1/payments/initiate")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(initReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Invalid payment method")));
    }

    @Test
    @DisplayName("Delivery State Trust 1: Valid Maharashtra state (27) and Maharashtra pincode (413304) accepted")
    void testDeliveryState1_ValidMaharashtraStateAndMaharashtraPincode() throws Exception {
        ProductCategory cat = categoryRepository.findByCodeIgnoreCase("PESTICIDES_FUNGICIDES").orElseThrow();
        TreatmentRequestCreateRequest req = new TreatmentRequestCreateRequest();
        req.setRequiredCategoryId(cat.getId());
        req.setCropStage("FRUIT_SET");
        req.setOrchardAreaAcres(2.0);
        req.setTargetDiseaseKey("bacterial_blight");
        req.setProblemDescription("Blight control test");
        req.setQuantityNeeded("1 kg");
        req.setPreferredFulfillmentMode(FulfillmentMode.ANY);
        req.setDeliveryDistrict("Solapur");
        req.setDeliveryTaluka("Pandharpur");
        req.setDeliveryPincode("413304");
        req.setDeliveryStateCode("27");
        req.setUrgencyLevel(UrgencyLevel.NORMAL);

        MvcResult res = mockMvc.perform(post("/api/v1/treatment-requests")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        Long trId = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        TreatmentRequest tr = treatmentRequestRepository.findById(trId).orElseThrow();
        assertThat(tr.getDeliveryStateCode()).isEqualTo("27");
        assertThat(tr.getDeliveryPincode()).isEqualTo("413304");
    }

    @Test
    @DisplayName("Delivery State Trust 2: Valid Karnataka state (29) and Karnataka pincode (590001) accepted")
    void testDeliveryState2_ValidKarnatakaStateAndKarnatakaPincode() throws Exception {
        ProductCategory cat = categoryRepository.findByCodeIgnoreCase("PESTICIDES_FUNGICIDES").orElseThrow();
        TreatmentRequestCreateRequest req = new TreatmentRequestCreateRequest();
        req.setRequiredCategoryId(cat.getId());
        req.setCropStage("FRUIT_SET");
        req.setOrchardAreaAcres(2.0);
        req.setTargetDiseaseKey("bacterial_blight");
        req.setProblemDescription("Blight control test KA");
        req.setQuantityNeeded("1 kg");
        req.setPreferredFulfillmentMode(FulfillmentMode.ANY);
        req.setDeliveryDistrict("Belgaum");
        req.setDeliveryTaluka("Belgaum");
        req.setDeliveryPincode("590001");
        req.setDeliveryStateCode("29");
        req.setUrgencyLevel(UrgencyLevel.NORMAL);

        MvcResult res = mockMvc.perform(post("/api/v1/treatment-requests")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        Long trId = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        TreatmentRequest tr = treatmentRequestRepository.findById(trId).orElseThrow();
        assertThat(tr.getDeliveryStateCode()).isEqualTo("29");
        assertThat(tr.getDeliveryPincode()).isEqualTo("590001");
    }

    @Test
    @DisplayName("Delivery State Trust 3: Maharashtra pincode (413304) with Karnataka state (29) rejected")
    void testDeliveryState3_MaharashtraPincodeWithKarnatakaState_Rejected() throws Exception {
        ProductCategory cat = categoryRepository.findByCodeIgnoreCase("PESTICIDES_FUNGICIDES").orElseThrow();
        TreatmentRequestCreateRequest req = new TreatmentRequestCreateRequest();
        req.setRequiredCategoryId(cat.getId());
        req.setCropStage("FRUIT_SET");
        req.setOrchardAreaAcres(2.0);
        req.setTargetDiseaseKey("bacterial_blight");
        req.setProblemDescription("Mismatch test");
        req.setQuantityNeeded("1 kg");
        req.setPreferredFulfillmentMode(FulfillmentMode.ANY);
        req.setDeliveryDistrict("Solapur");
        req.setDeliveryTaluka("Pandharpur");
        req.setDeliveryPincode("413304"); // Maharashtra pincode
        req.setDeliveryStateCode("29");   // Karnataka state code
        req.setUrgencyLevel(UrgencyLevel.NORMAL);

        mockMvc.perform(post("/api/v1/treatment-requests")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Delivery state and pincode mismatch")));
    }

    @Test
    @DisplayName("Delivery State Trust 4: Karnataka pincode (590001) with Maharashtra state (27) rejected")
    void testDeliveryState4_KarnatakaPincodeWithMaharashtraState_Rejected() throws Exception {
        ProductCategory cat = categoryRepository.findByCodeIgnoreCase("PESTICIDES_FUNGICIDES").orElseThrow();
        TreatmentRequestCreateRequest req = new TreatmentRequestCreateRequest();
        req.setRequiredCategoryId(cat.getId());
        req.setCropStage("FRUIT_SET");
        req.setOrchardAreaAcres(2.0);
        req.setTargetDiseaseKey("bacterial_blight");
        req.setProblemDescription("Mismatch test KA/MH");
        req.setQuantityNeeded("1 kg");
        req.setPreferredFulfillmentMode(FulfillmentMode.ANY);
        req.setDeliveryDistrict("Belgaum");
        req.setDeliveryTaluka("Belgaum");
        req.setDeliveryPincode("590001"); // Karnataka pincode
        req.setDeliveryStateCode("27");   // Maharashtra state code
        req.setUrgencyLevel(UrgencyLevel.NORMAL);

        mockMvc.perform(post("/api/v1/treatment-requests")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Delivery state and pincode mismatch")));
    }

    @Test
    @DisplayName("Delivery State Trust 5: Unknown GST state code (99) rejected")
    void testDeliveryState5_UnknownGSTStateCode_Rejected() throws Exception {
        ProductCategory cat = categoryRepository.findByCodeIgnoreCase("PESTICIDES_FUNGICIDES").orElseThrow();
        TreatmentRequestCreateRequest req = new TreatmentRequestCreateRequest();
        req.setRequiredCategoryId(cat.getId());
        req.setCropStage("FRUIT_SET");
        req.setOrchardAreaAcres(2.0);
        req.setTargetDiseaseKey("bacterial_blight");
        req.setProblemDescription("Unknown state code test");
        req.setQuantityNeeded("1 kg");
        req.setPreferredFulfillmentMode(FulfillmentMode.ANY);
        req.setDeliveryDistrict("Solapur");
        req.setDeliveryTaluka("Pandharpur");
        req.setDeliveryPincode("413304");
        req.setDeliveryStateCode("99"); // Unknown state code
        req.setUrgencyLevel(UrgencyLevel.NORMAL);

        mockMvc.perform(post("/api/v1/treatment-requests")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Unknown GST state code")));
    }

    @Test
    @DisplayName("Delivery State Trust 6: Missing delivery state rejects quotation draft / submission")
    void testDeliveryState6_MissingDeliveryState_QuotationDraftOrSubmissionRejected() throws Exception {
        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode(null);
        tr.setDeliveryPincode(null);
        treatmentRequestRepository.save(tr);

        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Quote without delivery state");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 5, BigDecimal.valueOf(400.00), "380899", "No state line");
        draftReq.setItems(Collections.singletonList(item));

        mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Missing delivery state")));

        tr.setDeliveryStateCode("27");
        tr.setDeliveryPincode("413304");
        treatmentRequestRepository.save(tr);
    }

    @Test
    @DisplayName("Delivery State Trust 7: Changed delivery address after quotation creation does not alter stored quotation revision or order")
    void testDeliveryState7_ChangedDeliveryAddressAfterQuotationCreation_PreservesSnapshotImmutability() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("27AAAAA0000A1Z5");
        s.setGstStateCode("27");
        sellerRepository.save(s);

        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode("27");
        tr.setDeliveryPincode("413304");
        treatmentRequestRepository.save(tr);

        // 1. Create and submit quotation (intra-state MH)
        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Snapshot immutability test quote");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "380899", "Immutability item");
        draftReq.setItems(Collections.singletonList(item));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO draftDto = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);
        Long qId = draftDto.getId();

        mockMvc.perform(post("/api/v1/quotations/seller/" + qId + "/submit")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk());

        // 2. Farmer accepts quotation
        AcceptRevisionRequest acceptReq = new AcceptRevisionRequest(1);
        mockMvc.perform(post("/api/v1/quotations/farmer/" + qId + "/accept")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(acceptReq)))
                .andExpect(status().isOk());

        // 3. Farmer checks out
        CheckoutRequest checkoutReq = new CheckoutRequest();
        checkoutReq.setQuotationId(qId);
        checkoutReq.setPaymentMethod("OFFLINE_CASH_ON_DELIVERY");
        checkoutReq.setShippingAddress("Farm Gate 1, Pandharpur, Solapur");
        checkoutReq.setContactPhone("+919833000001");

        MvcResult checkoutRes = mockMvc.perform(post("/api/v1/orders/checkout")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andReturn();

        CheckoutResponse orderResponse = objectMapper.readValue(checkoutRes.getResponse().getContentAsString(), CheckoutResponse.class);
        Long orderId = orderResponse.getOrderId();

        QuotationItemDTO checkoutItem = orderResponse.getItems().get(0);
        assertThat(checkoutItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(checkoutItem.getSgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(checkoutItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(checkoutItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(checkoutItem.getTaxComponentLabel()).isEqualTo("CGST + SGST");

        // 4. Farmer modifies the Treatment Request delivery address post-order to Karnataka
        tr.setDeliveryStateCode("29");
        tr.setDeliveryPincode("590001");
        tr.setDeliveryDistrict("Belgaum");
        treatmentRequestRepository.save(tr);

        // 5. Verify that Quotation Revision and Order Items maintain original frozen CGST/SGST snapshots
        var revItems = quotationRevisionItemRepository.findByQuotationIdAndRevisionNumberOrderBySellerInventoryIdAsc(qId, 1);
        QuotationRevisionItem revItem = revItems.get(0);
        assertThat(revItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(revItem.getSgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(revItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(revItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(revItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(revItem.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));

        var orderItems = orderItemRepository.findByOrderId(orderId);
        OrderItem oItem = orderItems.get(0);
        assertThat(oItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(oItem.getSgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(oItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(oItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(oItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(oItem.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));
        assertThat(oItem.getTaxJurisdiction()).isEqualTo("DEFAULT");

        // Verify Order Details API endpoint (/api/v1/orders/{id}) retrieves exact CGST + SGST snapshot
        MvcResult getOrderRes = mockMvc.perform(get("/api/v1/orders/" + orderId)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andReturn();

        CheckoutResponse fetchedOrder = objectMapper.readValue(getOrderRes.getResponse().getContentAsString(), CheckoutResponse.class);
        QuotationItemDTO fetchedItem = fetchedOrder.getItems().get(0);
        assertThat(fetchedItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(fetchedItem.getSgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(fetchedItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(fetchedItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(fetchedItem.getTaxComponentLabel()).isEqualTo("CGST + SGST");

        // Restore
        tr.setDeliveryStateCode("27");
        tr.setDeliveryPincode("413304");
        treatmentRequestRepository.save(tr);
    }

    @Test
    @DisplayName("Delivery State Trust 8: Seller GSTIN state differing from verified delivery state applies IGST only")
    void testDeliveryState8_SellerGSTINStateDifferingFromVerifiedDeliveryState_AppliesIGSTOnly() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("27AAAAA0000A1Z5"); // Maharashtra GSTIN
        s.setGstStateCode("27");
        sellerRepository.save(s);

        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode("29"); // Karnataka
        tr.setDeliveryPincode("590001"); // Belgaum, Karnataka
        tr.setDeliveryDistrict("Belgaum");
        treatmentRequestRepository.save(tr);

        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Interstate tax application test");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "380899", "Interstate item");
        draftReq.setItems(Collections.singletonList(item));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDto = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);
        QuotationItemDTO lineItem = qDto.getCurrentRevision().getItems().get(0);

        assertThat(lineItem.getIgstRate()).isEqualByComparingTo(BigDecimal.valueOf(5.00));
        assertThat(lineItem.getCgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getTaxComponentLabel()).isEqualTo("IGST");
        assertThat(lineItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(lineItem.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));

        // Restore
        tr.setDeliveryStateCode("27");
        tr.setDeliveryPincode("413304");
        treatmentRequestRepository.save(tr);
    }

    @Test
    @DisplayName("Delivery State Trust 9: Ambiguous PIN prefix (160017) without explicit state is rejected")
    void testDeliveryState9_AmbiguousPinPrefixWithoutState_Rejected() throws Exception {
        ProductCategory cat = categoryRepository.findByCodeIgnoreCase("PESTICIDES_FUNGICIDES").orElseThrow();
        TreatmentRequestCreateRequest req = new TreatmentRequestCreateRequest();
        req.setRequiredCategoryId(cat.getId());
        req.setCropStage("FRUIT_SET");
        req.setOrchardAreaAcres(2.0);
        req.setTargetDiseaseKey("bacterial_blight");
        req.setProblemDescription("Ambiguous prefix without state test");
        req.setQuantityNeeded("1 kg");
        req.setPreferredFulfillmentMode(FulfillmentMode.ANY);
        req.setDeliveryDistrict("Chandigarh");
        req.setDeliveryTaluka("Chandigarh");
        req.setDeliveryPincode("160017"); // Ambiguous prefix 16 (Punjab / Chandigarh)
        req.setDeliveryStateCode(null);    // Omitted state
        req.setUrgencyLevel(UrgencyLevel.NORMAL);

        mockMvc.perform(post("/api/v1/treatment-requests")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Ambiguous postal PIN prefix")))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("An explicit delivery state code is required")));
    }

    @Test
    @DisplayName("Delivery State Trust 10: Ambiguous PIN prefix (160017) with valid candidate state (04) is accepted")
    void testDeliveryState10_AmbiguousPinPrefixWithValidCandidateState_Accepted() throws Exception {
        ProductCategory cat = categoryRepository.findByCodeIgnoreCase("PESTICIDES_FUNGICIDES").orElseThrow();
        TreatmentRequestCreateRequest req = new TreatmentRequestCreateRequest();
        req.setRequiredCategoryId(cat.getId());
        req.setCropStage("FRUIT_SET");
        req.setOrchardAreaAcres(2.0);
        req.setTargetDiseaseKey("bacterial_blight");
        req.setProblemDescription("Ambiguous prefix with valid state test");
        req.setQuantityNeeded("1 kg");
        req.setPreferredFulfillmentMode(FulfillmentMode.ANY);
        req.setDeliveryDistrict("Chandigarh");
        req.setDeliveryTaluka("Chandigarh");
        req.setDeliveryPincode("160017");
        req.setDeliveryStateCode("04"); // Chandigarh candidate
        req.setUrgencyLevel(UrgencyLevel.NORMAL);

        MvcResult res = mockMvc.perform(post("/api/v1/treatment-requests")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        Long trId = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
        TreatmentRequest tr = treatmentRequestRepository.findById(trId).orElseThrow();
        assertThat(tr.getDeliveryStateCode()).isEqualTo("04");
        assertThat(tr.getDeliveryPincode()).isEqualTo("160017");
    }

    @Test
    @DisplayName("Delivery State Trust 11: Army Postal Service PIN (900001) is rejected")
    void testDeliveryState11_ArmyPostalServicePin_Rejected() throws Exception {
        ProductCategory cat = categoryRepository.findByCodeIgnoreCase("PESTICIDES_FUNGICIDES").orElseThrow();
        TreatmentRequestCreateRequest req = new TreatmentRequestCreateRequest();
        req.setRequiredCategoryId(cat.getId());
        req.setCropStage("FRUIT_SET");
        req.setOrchardAreaAcres(2.0);
        req.setTargetDiseaseKey("bacterial_blight");
        req.setProblemDescription("APS PIN test");
        req.setQuantityNeeded("1 kg");
        req.setPreferredFulfillmentMode(FulfillmentMode.ANY);
        req.setDeliveryDistrict("Solapur");
        req.setDeliveryTaluka("Pandharpur");
        req.setDeliveryPincode("900001"); // APS PIN
        req.setDeliveryStateCode("27");
        req.setUrgencyLevel(UrgencyLevel.NORMAL);

        mockMvc.perform(post("/api/v1/treatment-requests")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Army Postal Service (APS/FPO)")));
    }

    @Test
    @DisplayName("Tax Calculation & Snapshot: Intra-UT Supply applies CGST + UTGST and persists exact item snapshot")
    void testTaxCalculation_IntraUT_AppliesCGSTAndUTGST_AndPersistsSnapshot() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("04AAAAA0000A1Z5");
        s.setGstStateCode("04"); // Chandigarh (Union Territory without legislature)
        sellerRepository.save(s);

        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode("04");
        tr.setDeliveryPincode("160017"); // Chandigarh PIN
        tr.setDeliveryDistrict("Chandigarh");
        treatmentRequestRepository.save(tr);

        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Intra-UT Chandigarh quotation");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "380899", "UT line item");
        draftReq.setItems(Collections.singletonList(item));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDto = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);
        Long qId = qDto.getId();
        QuotationItemDTO lineItem = qDto.getCurrentRevision().getItems().get(0);

        // Under UTGST Act, 2017, intra-UT supply levies CGST + UTGST (never displayed as SGST)
        assertThat(lineItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(lineItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(lineItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getTaxComponentLabel()).isEqualTo("CGST + UTGST");
        assertThat(lineItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(lineItem.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));
        assertThat(qDto.getCurrentRevision().getSubtotal()).isEqualByComparingTo(BigDecimal.valueOf(4000.00));
        assertThat(qDto.getCurrentRevision().getTaxTotal()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(qDto.getCurrentRevision().getGrandTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));

        // Submit quotation
        mockMvc.perform(post("/api/v1/quotations/seller/" + qId + "/submit")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk());

        // Accept quotation
        AcceptRevisionRequest acceptReq = new AcceptRevisionRequest(1);
        mockMvc.perform(post("/api/v1/quotations/farmer/" + qId + "/accept")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(acceptReq)))
                .andExpect(status().isOk());

        // Checkout order
        CheckoutRequest checkoutReq = new CheckoutRequest();
        checkoutReq.setQuotationId(qId);
        checkoutReq.setPaymentMethod("OFFLINE_CASH_ON_DELIVERY");
        checkoutReq.setShippingAddress("Sector 17, Chandigarh");
        checkoutReq.setContactPhone("+919833000001");

        MvcResult checkoutRes = mockMvc.perform(post("/api/v1/orders/checkout")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andReturn();

        CheckoutResponse orderResponse = objectMapper.readValue(checkoutRes.getResponse().getContentAsString(), CheckoutResponse.class);
        Long orderId = orderResponse.getOrderId();

        QuotationItemDTO checkoutItem = orderResponse.getItems().get(0);
        assertThat(checkoutItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(checkoutItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(checkoutItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(checkoutItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(checkoutItem.getTaxComponentLabel()).isEqualTo("CGST + UTGST");

        // Verify persisted QuotationRevisionItem snapshot
        var revItems = quotationRevisionItemRepository.findByQuotationIdAndRevisionNumberOrderBySellerInventoryIdAsc(qId, 1);
        QuotationRevisionItem revItem = revItems.get(0);
        assertThat(revItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(revItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(revItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(revItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(revItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(revItem.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));

        // Verify persisted OrderItem snapshot
        var orderItems = orderItemRepository.findByOrderId(orderId);
        OrderItem oItem = orderItems.get(0);
        assertThat(oItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(oItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(oItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(oItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(oItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(oItem.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));

        // Verify Order Details API endpoint (/api/v1/orders/{id}) retrieves exact UTGST snapshot
        MvcResult getOrderRes = mockMvc.perform(get("/api/v1/orders/" + orderId)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andReturn();

        CheckoutResponse fetchedOrder = objectMapper.readValue(getOrderRes.getResponse().getContentAsString(), CheckoutResponse.class);
        QuotationItemDTO fetchedItem = fetchedOrder.getItems().get(0);
        assertThat(fetchedItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(fetchedItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(fetchedItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(fetchedItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(fetchedItem.getTaxComponentLabel()).isEqualTo("CGST + UTGST");

        // Restore
        s.setGstin("27AAAAA0000A1Z5");
        s.setGstStateCode("27");
        sellerRepository.save(s);
        tr.setDeliveryStateCode("27");
        tr.setDeliveryPincode("413304");
        tr.setDeliveryDistrict("Solapur");
        treatmentRequestRepository.save(tr);
    }

    @Test
    @DisplayName("Tax Calculation & Snapshot: Legacy Code 25 Seller with Intra-UT Supply preserves GSTIN identity and calculates CGST + UTGST")
    void testTaxCalculation_LegacyCode25Seller_IntraUTSupply_PreservesGSTIN_AndCalculatesCGSTAndUTGST() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("25AAAAA0000A1Z5");
        s.setGstStateCode("25"); // Legacy Daman and Diu code
        sellerRepository.save(s);

        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode("26"); // Merged UT code
        tr.setDeliveryPincode("396210"); // Daman PIN
        tr.setDeliveryDistrict("Daman");
        treatmentRequestRepository.save(tr);

        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Legacy 25 Intra-UT supply quote");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "380899", "Daman item");
        draftReq.setItems(Collections.singletonList(item));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDto = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);
        Long qId = qDto.getId();
        QuotationItemDTO lineItem = qDto.getCurrentRevision().getItems().get(0);

        // 1. Verify seller's registered GST state code in DB is strictly PRESERVED as "25" (never rewritten to "26")
        Seller verifiedSeller = sellerRepository.findById(seller.getId()).orElseThrow();
        assertThat(verifiedSeller.getGstStateCode()).isEqualTo("25");
        assertThat(verifiedSeller.getGstin()).isEqualTo("25AAAAA0000A1Z5");

        // 2. Supply within merged UT is intra-UT (CGST + UTGST, never SGST)
        assertThat(lineItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(lineItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(lineItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getTaxComponentLabel()).isEqualTo("CGST + UTGST");
        assertThat(lineItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(lineItem.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));

        // Submit, accept, and checkout to verify persisted snapshots
        mockMvc.perform(post("/api/v1/quotations/seller/" + qId + "/submit")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk());

        AcceptRevisionRequest acceptReq = new AcceptRevisionRequest(1);
        mockMvc.perform(post("/api/v1/quotations/farmer/" + qId + "/accept")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(acceptReq)))
                .andExpect(status().isOk());

        CheckoutRequest checkoutReq = new CheckoutRequest();
        checkoutReq.setQuotationId(qId);
        checkoutReq.setPaymentMethod("OFFLINE_CASH_ON_DELIVERY");
        checkoutReq.setShippingAddress("Nani Daman, Daman");
        checkoutReq.setContactPhone("+919833000001");

        MvcResult checkoutRes = mockMvc.perform(post("/api/v1/orders/checkout")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andReturn();

        CheckoutResponse orderResponse = objectMapper.readValue(checkoutRes.getResponse().getContentAsString(), CheckoutResponse.class);
        Long orderId = orderResponse.getOrderId();

        QuotationItemDTO checkoutItem = orderResponse.getItems().get(0);
        assertThat(checkoutItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(checkoutItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(checkoutItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(checkoutItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(checkoutItem.getTaxComponentLabel()).isEqualTo("CGST + UTGST");

        // Check persisted revision item snapshot
        var revItems = quotationRevisionItemRepository.findByQuotationIdAndRevisionNumberOrderBySellerInventoryIdAsc(qId, 1);
        QuotationRevisionItem revItem = revItems.get(0);
        assertThat(revItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(revItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(revItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(revItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(revItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));

        // Check persisted order item snapshot
        var orderItems = orderItemRepository.findByOrderId(orderId);
        OrderItem oItem = orderItems.get(0);
        assertThat(oItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(oItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(oItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(oItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(oItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));

        // Verify Order Details API endpoint (/api/v1/orders/{id}) retrieves exact UTGST snapshot
        MvcResult getOrderRes = mockMvc.perform(get("/api/v1/orders/" + orderId)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andReturn();

        CheckoutResponse fetchedOrder = objectMapper.readValue(getOrderRes.getResponse().getContentAsString(), CheckoutResponse.class);
        QuotationItemDTO fetchedItem = fetchedOrder.getItems().get(0);
        assertThat(fetchedItem.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(fetchedItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(fetchedItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(fetchedItem.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(fetchedItem.getTaxComponentLabel()).isEqualTo("CGST + UTGST");

        // Verify seller state code remains strictly "25" post-order
        Seller postOrderSeller = sellerRepository.findById(seller.getId()).orElseThrow();
        assertThat(postOrderSeller.getGstStateCode()).isEqualTo("25");

        // Restore
        s.setGstin("27AAAAA0000A1Z5");
        s.setGstStateCode("27");
        sellerRepository.save(s);
        tr.setDeliveryStateCode("27");
        tr.setDeliveryPincode("413304");
        tr.setDeliveryDistrict("Solapur");
        treatmentRequestRepository.save(tr);
    }

    @Test
    @DisplayName("Tax Calculation & Snapshot: Legacy Code 25 Seller with Interstate Supply preserves GSTIN identity and applies IGST")
    void testTaxCalculation_LegacyCode25Seller_InterstateSupply_PreservesGSTIN_AndCalculatesIGST() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("25AAAAA0000A1Z5");
        s.setGstStateCode("25"); // Legacy Daman and Diu code
        sellerRepository.save(s);

        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode("27"); // Maharashtra
        tr.setDeliveryPincode("413304"); // Solapur PIN
        tr.setDeliveryDistrict("Solapur");
        treatmentRequestRepository.save(tr);

        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Legacy 25 to MH Interstate quote");
        AddLineItemRequest item = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "380899", "Interstate item");
        draftReq.setItems(Collections.singletonList(item));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDto = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);
        QuotationItemDTO lineItem = qDto.getCurrentRevision().getItems().get(0);

        // Verify seller state code is strictly preserved as "25"
        Seller verifiedSeller = sellerRepository.findById(seller.getId()).orElseThrow();
        assertThat(verifiedSeller.getGstStateCode()).isEqualTo("25");

        // Inter-state supply from UT 25/26 to State 27 applies IGST only
        assertThat(lineItem.getIgstRate()).isEqualByComparingTo(BigDecimal.valueOf(5.00));
        assertThat(lineItem.getCgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItem.getTaxComponentLabel()).isEqualTo("IGST");
        assertThat(lineItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(lineItem.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));

        // Submit quotation
        mockMvc.perform(post("/api/v1/quotations/seller/" + qDto.getId() + "/submit")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk());

        // Accept revision
        AcceptRevisionRequest acceptReq = new AcceptRevisionRequest(1);
        mockMvc.perform(post("/api/v1/quotations/farmer/" + qDto.getId() + "/accept")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(acceptReq)))
                .andExpect(status().isOk());

        // Checkout order
        CheckoutRequest checkoutReq = new CheckoutRequest();
        checkoutReq.setQuotationId(qDto.getId());
        checkoutReq.setPaymentMethod("OFFLINE_CASH_ON_DELIVERY");
        checkoutReq.setShippingAddress("Market Yard, Solapur");
        checkoutReq.setContactPhone("+919833000001");

        MvcResult checkoutRes = mockMvc.perform(post("/api/v1/orders/checkout")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andReturn();

        CheckoutResponse orderResponse = objectMapper.readValue(checkoutRes.getResponse().getContentAsString(), CheckoutResponse.class);
        Long orderId = orderResponse.getOrderId();

        QuotationItemDTO checkoutItem = orderResponse.getItems().get(0);
        assertThat(checkoutItem.getIgstRate()).isEqualByComparingTo(BigDecimal.valueOf(5.00));
        assertThat(checkoutItem.getCgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(checkoutItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(checkoutItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(checkoutItem.getTaxComponentLabel()).isEqualTo("IGST");

        // Verify persisted OrderItem snapshot
        var orderItems = orderItemRepository.findByOrderId(orderId);
        OrderItem oItem = orderItems.get(0);
        assertThat(oItem.getIgstRate()).isEqualByComparingTo(BigDecimal.valueOf(5.00));
        assertThat(oItem.getCgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(oItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(oItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(oItem.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(oItem.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));

        // Verify Order Details API endpoint (/api/v1/orders/{id}) retrieves exact IGST snapshot
        MvcResult getOrderRes = mockMvc.perform(get("/api/v1/orders/" + orderId)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andReturn();

        CheckoutResponse fetchedOrder = objectMapper.readValue(getOrderRes.getResponse().getContentAsString(), CheckoutResponse.class);
        QuotationItemDTO fetchedItem = fetchedOrder.getItems().get(0);
        assertThat(fetchedItem.getIgstRate()).isEqualByComparingTo(BigDecimal.valueOf(5.00));
        assertThat(fetchedItem.getCgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(fetchedItem.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(fetchedItem.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(fetchedItem.getTaxComponentLabel()).isEqualTo("IGST");

        // Restore
        s.setGstin("27AAAAA0000A1Z5");
        s.setGstStateCode("27");
        sellerRepository.save(s);
    }

    @Test
    @DisplayName("Tax Calculation: Legacy Code 28 Delivery resolves to AP (37) and applies CGST + SGST for AP Seller")
    void testTaxCalculation_LegacyCode28_ResolvesToAP_IntrastateWhenAPSeller() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("37AAAAA0000A1Z5");
        s.setGstStateCode("37"); // Andhra Pradesh seller
        sellerRepository.save(s);

        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode("28");
        tr.setDeliveryPincode("520001");
        tr.setDeliveryDistrict("Krishna");
        treatmentRequestRepository.save(tr);

        CreateQuotationDraftRequest draftReqAP = new CreateQuotationDraftRequest();
        draftReqAP.setTreatmentRequestId(treatmentRequestId);
        draftReqAP.setFarmerUserId(farmerUser.getId());
        draftReqAP.setNotes("AP Seller to Legacy 28 (Vijayawada PIN) quote");
        AddLineItemRequest itemAP = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "380899", "AP item");
        draftReqAP.setItems(Collections.singletonList(itemAP));

        MvcResult draftResAP = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReqAP)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDtoAP = objectMapper.readValue(draftResAP.getResponse().getContentAsString(), QuotationDTO.class);
        QuotationItemDTO lineItemAP = qDtoAP.getCurrentRevision().getItems().get(0);

        // Intra-state AP to AP: CGST + SGST
        assertThat(lineItemAP.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(lineItemAP.getSgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(lineItemAP.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItemAP.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItemAP.getTaxComponentLabel()).isEqualTo("CGST + SGST");
        assertThat(lineItemAP.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(lineItemAP.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));

        // Restore
        s.setGstin("27AAAAA0000A1Z5");
        s.setGstStateCode("27");
        sellerRepository.save(s);
        tr.setDeliveryStateCode("27");
        tr.setDeliveryPincode("413304");
        tr.setDeliveryDistrict("Solapur");
        treatmentRequestRepository.save(tr);
    }

    @Test
    @DisplayName("Tax Calculation: Legacy Code 28 Delivery resolves to Telangana (36) and applies IGST for AP Seller")
    void testTaxCalculation_LegacyCode28_ResolvesToTelangana_InterstateWhenAPSeller() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("37AAAAA0000A1Z5");
        s.setGstStateCode("37"); // Andhra Pradesh seller
        sellerRepository.save(s);

        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode("28");
        tr.setDeliveryPincode("500001");
        tr.setDeliveryDistrict("Hyderabad");
        treatmentRequestRepository.save(tr);

        CreateQuotationDraftRequest draftReqTG = new CreateQuotationDraftRequest();
        draftReqTG.setTreatmentRequestId(treatmentRequestId);
        draftReqTG.setFarmerUserId(farmerUser.getId());
        draftReqTG.setNotes("AP Seller to Legacy 28 (Hyderabad PIN) quote");
        AddLineItemRequest itemTG = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "380899", "TG item");
        draftReqTG.setItems(Collections.singletonList(itemTG));

        MvcResult draftResTG = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReqTG)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDtoTG = objectMapper.readValue(draftResTG.getResponse().getContentAsString(), QuotationDTO.class);
        QuotationItemDTO lineItemTG = qDtoTG.getCurrentRevision().getItems().get(0);

        // Interstate AP (37) to Telangana (36): IGST only
        assertThat(lineItemTG.getIgstRate()).isEqualByComparingTo(BigDecimal.valueOf(5.00));
        assertThat(lineItemTG.getCgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItemTG.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItemTG.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItemTG.getTaxComponentLabel()).isEqualTo("IGST");
        assertThat(lineItemTG.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(lineItemTG.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));

        // Restore
        s.setGstin("27AAAAA0000A1Z5");
        s.setGstStateCode("27");
        sellerRepository.save(s);
        tr.setDeliveryStateCode("27");
        tr.setDeliveryPincode("413304");
        tr.setDeliveryDistrict("Solapur");
        treatmentRequestRepository.save(tr);
    }

    @Test
    @DisplayName("Tax Calculation: Legacy Code 28 Delivery resolves to AP (37) and applies IGST for MH Seller")
    void testTaxCalculation_LegacyCode28_ResolvesToAP_InterstateWhenMHSeller() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("27AAAAA0000A1Z5");
        s.setGstStateCode("27"); // Maharashtra seller
        sellerRepository.save(s);

        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode("28");
        tr.setDeliveryPincode("520001");
        tr.setDeliveryDistrict("Krishna");
        treatmentRequestRepository.save(tr);

        CreateQuotationDraftRequest draftReqMHtoAP = new CreateQuotationDraftRequest();
        draftReqMHtoAP.setTreatmentRequestId(treatmentRequestId);
        draftReqMHtoAP.setFarmerUserId(farmerUser.getId());
        draftReqMHtoAP.setNotes("MH Seller to Legacy 28 (AP PIN) quote");
        AddLineItemRequest itemMHtoAP = new AddLineItemRequest(inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00), "380899", "MH-AP item");
        draftReqMHtoAP.setItems(Collections.singletonList(itemMHtoAP));

        MvcResult draftResMHtoAP = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReqMHtoAP)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDtoMHtoAP = objectMapper.readValue(draftResMHtoAP.getResponse().getContentAsString(), QuotationDTO.class);
        QuotationItemDTO lineItemMHtoAP = qDtoMHtoAP.getCurrentRevision().getItems().get(0);

        // Interstate MH (27) to AP (37): IGST only
        assertThat(lineItemMHtoAP.getIgstRate()).isEqualByComparingTo(BigDecimal.valueOf(5.00));
        assertThat(lineItemMHtoAP.getCgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItemMHtoAP.getSgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItemMHtoAP.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(lineItemMHtoAP.getTaxComponentLabel()).isEqualTo("IGST");
        assertThat(lineItemMHtoAP.getTaxAmount()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(lineItemMHtoAP.getLineTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));

        // Restore
        tr.setDeliveryStateCode("27");
        tr.setDeliveryPincode("413304");
        tr.setDeliveryDistrict("Solapur");
        treatmentRequestRepository.save(tr);
    }
}
