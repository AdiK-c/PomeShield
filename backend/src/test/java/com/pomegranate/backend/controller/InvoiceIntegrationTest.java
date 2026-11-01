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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@org.springframework.transaction.annotation.Transactional
public class InvoiceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SellerRepository sellerRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductCategoryRepository categoryRepository;

    @Autowired
    private SellerInventoryRepository inventoryRepository;

    @Autowired
    private TreatmentRequestRepository treatmentRequestRepository;

    @Autowired
    private QuotationRepository quotationRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private StatutoryTaxRateRepository statutoryTaxRateRepository;

    private String adminToken;
    private String farmerToken;
    private String sellerToken;
    private String otherFarmerToken;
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

        // Register a second farmer for authorization tests
        if (userRepository.findByUsername("farmer_other_inv").isEmpty()) {
            registerUser("farmer_other_inv", "farmer_other_inv@example.com", "Other Farmer", "+919833999999");
        }
        otherFarmerToken = obtainAccessToken("farmer_other_inv", "Pomegranate@2026");

        // Onboard Seller
        sellerToken = onboardSeller("seller_invoice_test", "TL-INV-001", LicenseType.PESTICIDE_RETAIL, "LIC-INV-001");
        User sellerUser = userRepository.findByUsername("seller_invoice_test").orElseThrow();
        seller = sellerRepository.findByUserId(sellerUser.getId()).orElseThrow();

        ProductCategory cat = categoryRepository.findByCodeIgnoreCase("PESTICIDES_FUNGICIDES").orElseThrow();

        // Create Product
        product = new Product();
        product.setCategory(cat);
        product.setBrandName("CopperOxide 500WP");
        product.setGenericChemicalName("Copper Oxide 50% WP");
        product.setManufacturer("AgroSolutions India");
        product.setStandardPackSize("500 g");
        product.setTargetCrop("Pomegranate");
        product.setActive(true);
        product = productRepository.save(product);

        // Create Inventory
        inventory = new SellerInventory();
        inventory.setSeller(seller);
        inventory.setProduct(product);
        inventory.setBatchNumber("BATCH-INV-100");
        inventory.setStockQuantity(100);
        inventory.setReservedQuantity(0);
        inventory.setUnitOfMeasure("packet");
        inventory.setMrpInr(BigDecimal.valueOf(450.00));
        inventory.setSellingPriceInr(BigDecimal.valueOf(400.00));
        inventory.setAvailable(true);
        inventory = inventoryRepository.save(inventory);

        // Create Treatment Request
        treatmentRequestId = createTreatmentRequestHelper(farmerToken, cat.getId(), "Solapur", "Pandharpur");

        // Farmer grants consent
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

        // Seller accepts match
        SellerRespondMatchRequest respondReq = new SellerRespondMatchRequest();
        respondReq.setResponse(SellerMatchStatus.INTERESTED);

        mockMvc.perform(post("/api/v1/seller/requests/" + treatmentRequestId + "/respond")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(respondReq)))
                .andExpect(status().isOk());

        // Statutory tax rate for 380899 (5.00% = 2.50% CGST + 2.50% SGST, 5.00% IGST)
        User adminUser = userRepository.findByUsername("admin_system").orElseThrow();
        StatutoryTaxRate taxRate = new StatutoryTaxRate();
        taxRate.setHsnCode("380899");
        taxRate.setJurisdictionCode("DEFAULT");
        taxRate.setCgstRate(BigDecimal.valueOf(2.50));
        taxRate.setSgstRate(BigDecimal.valueOf(2.50));
        taxRate.setIgstRate(BigDecimal.valueOf(5.00));
        taxRate.setValidFrom(LocalDate.now().minusMonths(1));
        taxRate.setValidTo(LocalDate.now().plusYears(1));
        taxRate.setValidationSource("Statutory Agricultural Input Schedule");
        taxRate.setApprovedByUser(adminUser);
        taxRate.setApprovedAt(java.time.Instant.now());
        taxRate.setApprovalStatus(TaxApprovalStatus.ACTIVE);
        statutoryTaxRateRepository.save(taxRate);
    }

    private Long createOrderHelper(String sellerTok, String farmerTok, Long invId, Long prodId, int qty, BigDecimal price) throws Exception {
        CreateQuotationDraftRequest draftReq = new CreateQuotationDraftRequest();
        draftReq.setTreatmentRequestId(treatmentRequestId);
        draftReq.setFarmerUserId(farmerUser.getId());
        draftReq.setNotes("Invoice test order draft");
        AddLineItemRequest item = new AddLineItemRequest(invId, prodId, qty, price, "380899", "Test pesticide");
        draftReq.setItems(Collections.singletonList(item));

        MvcResult draftRes = mockMvc.perform(post("/api/v1/quotations/seller/draft")
                        .header("Authorization", "Bearer " + sellerTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(draftReq)))
                .andExpect(status().isCreated())
                .andReturn();

        QuotationDTO qDto = objectMapper.readValue(draftRes.getResponse().getContentAsString(), QuotationDTO.class);
        Long qId = qDto.getId();

        mockMvc.perform(post("/api/v1/quotations/seller/" + qId + "/submit")
                        .header("Authorization", "Bearer " + sellerTok))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/quotations/farmer/" + qId + "/accept")
                        .header("Authorization", "Bearer " + farmerTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AcceptRevisionRequest(1))))
                .andExpect(status().isOk());

        CheckoutRequest checkoutReq = new CheckoutRequest();
        checkoutReq.setQuotationId(qId);
        checkoutReq.setPaymentMethod("OFFLINE_CASH_ON_DELIVERY");
        checkoutReq.setShippingAddress("Plot 42, Pomegranate Orchard, Pandharpur, Solapur");
        checkoutReq.setContactPhone("+919833000001");

        MvcResult checkoutRes = mockMvc.perform(post("/api/v1/orders/checkout")
                        .header("Authorization", "Bearer " + farmerTok)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andReturn();

        CheckoutResponse orderResp = objectMapper.readValue(checkoutRes.getResponse().getContentAsString(), CheckoutResponse.class);
        return orderResp.getOrderId();
    }

    @Test
    @DisplayName("Level 1: Intra-state order invoice generates distinct CGST + SGST in JSON and rendered PDF")
    void testIntraStateInvoice_GeneratesAccurateJsonAndPdfWithCgstAndSgst() throws Exception {
        Long orderId = createOrderHelper(sellerToken, farmerToken, inventory.getId(), product.getId(), 10, BigDecimal.valueOf(400.00));

        // 1. JSON Invoice endpoint
        MvcResult jsonRes = mockMvc.perform(get("/api/v1/orders/" + orderId + "/invoice")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andReturn();

        InvoiceDTO invoice = objectMapper.readValue(jsonRes.getResponse().getContentAsString(), InvoiceDTO.class);
        assertThat(invoice.getOrderId()).isEqualTo(orderId);
        assertThat(invoice.getInvoiceNumber()).startsWith("INV-ORD-");
        assertThat(invoice.getSellerBusinessName()).isEqualTo(seller.getBusinessName());
        assertThat(invoice.getBuyerName()).isEqualTo(farmerUser.getFullName());
        assertThat(invoice.getShippingAddress()).contains("Plot 42, Pomegranate Orchard");

        // Tax separation
        assertThat(invoice.getSubtotal()).isEqualByComparingTo(BigDecimal.valueOf(4000.00));
        assertThat(invoice.getCgstTotal()).isEqualByComparingTo(BigDecimal.valueOf(100.00));
        assertThat(invoice.getSgstTotal()).isEqualByComparingTo(BigDecimal.valueOf(100.00));
        assertThat(invoice.getUtgstTotal()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(invoice.getIgstTotal()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(invoice.getTotalTax()).isEqualByComparingTo(BigDecimal.valueOf(200.00));
        assertThat(invoice.getGrandTotal()).isEqualByComparingTo(BigDecimal.valueOf(4200.00));

        InvoiceDTO.InvoiceItemDTO item = invoice.getItems().get(0);
        assertThat(item.getTaxComponentLabel()).isEqualTo("CGST + SGST");
        assertThat(item.getCgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(item.getSgstRate()).isEqualByComparingTo(BigDecimal.valueOf(2.50));
        assertThat(item.getUtgstRate()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(item.getIgstRate()).isEqualByComparingTo(BigDecimal.ZERO);

        // 2. PDF Download endpoint
        MvcResult pdfRes = mockMvc.perform(get("/api/v1/orders/" + orderId + "/invoice/pdf")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("inline; filename=\"Invoice-" + orderId + ".pdf\"")))
                .andReturn();

        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertThat(pdfBytes).isNotNull();
        assertThat(pdfBytes.length).isGreaterThan(1000);
        // Assert standard PDF header
        String headerStr = new String(pdfBytes, 0, 8);
        assertThat(headerStr).startsWith("%PDF-");
    }

    @Test
    @DisplayName("Level 1: Intra-UT order invoice generates distinct CGST + UTGST in JSON and rendered PDF")
    void testIntraUTInvoice_GeneratesAccurateJsonAndPdfWithCgstAndUtgst() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("04AAAAA0000A1Z5");
        s.setGstStateCode("04"); // Chandigarh UT
        sellerRepository.save(s);

        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode("04");
        tr.setDeliveryPincode("160017");
        tr.setDeliveryDistrict("Chandigarh");
        treatmentRequestRepository.save(tr);

        Long orderId = createOrderHelper(sellerToken, farmerToken, inventory.getId(), product.getId(), 5, BigDecimal.valueOf(400.00));

        MvcResult jsonRes = mockMvc.perform(get("/api/v1/orders/" + orderId + "/invoice")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andReturn();

        InvoiceDTO invoice = objectMapper.readValue(jsonRes.getResponse().getContentAsString(), InvoiceDTO.class);
        assertThat(invoice.getCgstTotal()).isEqualByComparingTo(BigDecimal.valueOf(50.00));
        assertThat(invoice.getUtgstTotal()).isEqualByComparingTo(BigDecimal.valueOf(50.00));
        assertThat(invoice.getSgstTotal()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(invoice.getIgstTotal()).isEqualByComparingTo(BigDecimal.ZERO);

        InvoiceDTO.InvoiceItemDTO item = invoice.getItems().get(0);
        assertThat(item.getTaxComponentLabel()).isEqualTo("CGST + UTGST");

        // PDF test
        MvcResult pdfRes = mockMvc.perform(get("/api/v1/orders/" + orderId + "/invoice/pdf")
                        .header("Authorization", "Bearer " + sellerToken)) // Seller downloading invoice
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andReturn();

        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertThat(new String(pdfBytes, 0, 8)).startsWith("%PDF-");

        // Restore
        s.setGstin("27AAAAA0000A1Z5");
        s.setGstStateCode("27");
        sellerRepository.save(s);
        tr.setDeliveryStateCode("27");
        tr.setDeliveryPincode("413304");
        treatmentRequestRepository.save(tr);
    }

    @Test
    @DisplayName("Level 1: Interstate order invoice generates distinct IGST in JSON and rendered PDF")
    void testInterstateInvoice_GeneratesAccurateJsonAndPdfWithIgstOnly() throws Exception {
        Seller s = sellerRepository.findById(seller.getId()).orElseThrow();
        s.setGstin("25AAAAA0000A1Z5");
        s.setGstStateCode("25"); // Legacy Diu code
        sellerRepository.save(s);

        TreatmentRequest tr = treatmentRequestRepository.findById(treatmentRequestId).orElseThrow();
        tr.setDeliveryStateCode("27"); // MH
        tr.setDeliveryPincode("413304");
        tr.setDeliveryDistrict("Solapur");
        treatmentRequestRepository.save(tr);

        Long orderId = createOrderHelper(sellerToken, farmerToken, inventory.getId(), product.getId(), 5, BigDecimal.valueOf(400.00));

        MvcResult jsonRes = mockMvc.perform(get("/api/v1/orders/" + orderId + "/invoice")
                        .header("Authorization", "Bearer " + adminToken)) // Admin accessing invoice
                .andExpect(status().isOk())
                .andReturn();

        InvoiceDTO invoice = objectMapper.readValue(jsonRes.getResponse().getContentAsString(), InvoiceDTO.class);
        assertThat(invoice.getIgstTotal()).isEqualByComparingTo(BigDecimal.valueOf(100.00));
        assertThat(invoice.getCgstTotal()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(invoice.getSgstTotal()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(invoice.getUtgstTotal()).isEqualByComparingTo(BigDecimal.ZERO);

        InvoiceDTO.InvoiceItemDTO item = invoice.getItems().get(0);
        assertThat(item.getTaxComponentLabel()).isEqualTo("IGST");

        MvcResult pdfRes = mockMvc.perform(get("/api/v1/orders/" + orderId + "/invoice/pdf")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andReturn();

        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertThat(new String(pdfBytes, 0, 8)).startsWith("%PDF-");

        // Restore
        s.setGstin("27AAAAA0000A1Z5");
        s.setGstStateCode("27");
        sellerRepository.save(s);
    }

    @Test
    @DisplayName("Level 1: Offline settlement receipt PDF generation works with valid receipt document URL")
    void testOfflineSettlementReceiptPdf_GeneratedAccurately() throws Exception {
        Long orderId = createOrderHelper(sellerToken, farmerToken, inventory.getId(), product.getId(), 5, BigDecimal.valueOf(400.00));

        OfflineSettlementRequest settleReq = new OfflineSettlementRequest();
        settleReq.setOrderId(orderId);
        settleReq.setAmountInPaise(210000L); // Full amount: 5 * 400 + 100 tax = 2100 = 210000 paise
        settleReq.setSettlementType("CASH_ON_DELIVERY");
        settleReq.setReferenceNote("Collected by farm delivery team");

        MvcResult settleRes = mockMvc.perform(post("/api/v1/orders/offline-settlement")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(settleReq)))
                .andExpect(status().isOk())
                .andReturn();

        OfflineSettlementReceiptDTO receiptDto = objectMapper.readValue(settleRes.getResponse().getContentAsString(), OfflineSettlementReceiptDTO.class);
        String receiptNum = receiptDto.getReceiptNumber();

        // Download receipt PDF
        MvcResult receiptPdfRes = mockMvc.perform(get("/api/v1/orders/" + orderId + "/receipts/" + receiptNum + "/pdf")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("inline; filename=\"Receipt-" + receiptNum + ".pdf\"")))
                .andReturn();

        byte[] receiptBytes = receiptPdfRes.getResponse().getContentAsByteArray();
        assertThat(receiptBytes).isNotNull();
        assertThat(new String(receiptBytes, 0, 8)).startsWith("%PDF-");
    }

    @Test
    @DisplayName("Level 1: Authorization enforcement - Unauthorized farmer receives 403 Forbidden")
    void testInvoiceAccessControl_OnlyAuthorizedPartiesCanAccess() throws Exception {
        Long orderId = createOrderHelper(sellerToken, farmerToken, inventory.getId(), product.getId(), 5, BigDecimal.valueOf(400.00));

        // Unauthorized farmer tries to view invoice
        mockMvc.perform(get("/api/v1/orders/" + orderId + "/invoice")
                        .header("Authorization", "Bearer " + otherFarmerToken))
                .andExpect(status().isForbidden());

        // Unauthorized farmer tries to download invoice PDF
        mockMvc.perform(get("/api/v1/orders/" + orderId + "/invoice/pdf")
                        .header("Authorization", "Bearer " + otherFarmerToken))
                .andExpect(status().isForbidden());

        // Unauthenticated access
        mockMvc.perform(get("/api/v1/orders/" + orderId + "/invoice"))
                .andExpect(status().isForbidden());

        // Non-existent order
        mockMvc.perform(get("/api/v1/orders/999999/invoice")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isNotFound());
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

    private Long createTreatmentRequestHelper(String fToken, Long catId, String district, String taluka) throws Exception {
        TreatmentRequestCreateRequest req = new TreatmentRequestCreateRequest();
        req.setRequiredCategoryId(catId);
        req.setCropStage("FLOWERING");
        req.setOrchardAreaAcres(3.5);
        req.setTargetDiseaseKey("bacterial_blight");
        req.setProblemDescription("Need fast delivery of bactericide");
        req.setQuantityNeeded("10 kg");
        req.setPreferredFulfillmentMode(FulfillmentMode.ANY);
        req.setDeliveryDistrict(district);
        req.setDeliveryTaluka(taluka);
        req.setDeliveryPincode("413304");
        req.setDeliveryStateCode("27");
        req.setUrgencyLevel(UrgencyLevel.HIGH);

        MvcResult res = mockMvc.perform(post("/api/v1/treatment-requests")
                        .header("Authorization", "Bearer " + fToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    @DisplayName("Invoice Endpoint Compatibility: /api/v1/invoices/order/{id}/pdf alias succeeds identically to canonical endpoint")
    void testInvoiceAliasEndpoint_SucceedsIdentically() throws Exception {
        Long orderId = createOrderHelper(sellerToken, farmerToken, inventory.getId(), product.getId(), 5, BigDecimal.valueOf(400.00));

        MvcResult pdfRes = mockMvc.perform(get("/api/v1/invoices/order/" + orderId + "/pdf")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andReturn();

        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertThat(pdfBytes).isNotNull();
        assertThat(new String(pdfBytes, 0, 8)).startsWith("%PDF-");
    }
}
