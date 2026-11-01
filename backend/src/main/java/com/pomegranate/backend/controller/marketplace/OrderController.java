package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.dto.marketplace.*;
import com.pomegranate.backend.service.marketplace.CheckoutService;
import com.pomegranate.backend.service.marketplace.InvoiceService;
import com.pomegranate.backend.service.marketplace.OfflineSettlementService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final CheckoutService checkoutService;
    private final OfflineSettlementService offlineSettlementService;
    private final InvoiceService invoiceService;

    public OrderController(CheckoutService checkoutService,
                           OfflineSettlementService offlineSettlementService,
                           InvoiceService invoiceService) {
        this.checkoutService = checkoutService;
        this.offlineSettlementService = offlineSettlementService;
        this.invoiceService = invoiceService;
    }

    @PostMapping("/checkout")
    public ResponseEntity<CheckoutResponse> checkout(
            @Valid @RequestBody CheckoutRequest request,
            Authentication authentication) {
        CheckoutResponse response = checkoutService.checkoutOrder(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/farmer")
    public ResponseEntity<List<CheckoutResponse>> getFarmerOrders(Authentication authentication) {
        List<CheckoutResponse> list = checkoutService.getOrdersForFarmer(authentication.getName());
        return ResponseEntity.ok(list);
    }

    @GetMapping("/seller")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<List<CheckoutResponse>> getSellerOrders(Authentication authentication) {
        List<CheckoutResponse> list = checkoutService.getOrdersForSeller(authentication.getName());
        return ResponseEntity.ok(list);
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<CheckoutResponse>> getAdminOrders(Authentication authentication) {
        List<CheckoutResponse> list = checkoutService.getAllOrders(authentication.getName());
        return ResponseEntity.ok(list);
    }

    @PatchMapping("/{id}/fulfillment")
    public ResponseEntity<CheckoutResponse> updateFulfillment(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateFulfillmentRequest request,
            Authentication authentication) {
        CheckoutResponse response = checkoutService.updateFulfillmentStatus(id, authentication.getName(), request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<CheckoutResponse> cancelOrder(
            @PathVariable("id") Long id,
            @RequestBody(required = false) CancelOrderRequest request,
            Authentication authentication) {
        String reason = (request != null) ? request.getReason() : null;
        CheckoutResponse response = checkoutService.cancelOrder(id, authentication.getName(), reason);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CheckoutResponse> getOrder(
            @PathVariable("id") Long id,
            Authentication authentication) {
        CheckoutResponse response = checkoutService.getOrderById(id, authentication.getName());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/invoice")
    public ResponseEntity<InvoiceDTO> getOrderInvoice(
            @PathVariable("id") Long id,
            Authentication authentication) {
        InvoiceDTO invoice = invoiceService.getInvoice(id, authentication.getName());
        return ResponseEntity.ok(invoice);
    }

    @GetMapping("/{id}/invoice/pdf")
    public ResponseEntity<byte[]> downloadInvoicePdf(
            @PathVariable("id") Long id,
            Authentication authentication) {
        byte[] pdfBytes = invoiceService.generateInvoicePdf(id, authentication.getName());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.inline().filename("Invoice-" + id + ".pdf").build());
        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }

    @GetMapping("/{id}/receipts/{receiptNumber}/pdf")
    public ResponseEntity<byte[]> downloadReceiptPdf(
            @PathVariable("id") Long id,
            @PathVariable("receiptNumber") String receiptNumber,
            Authentication authentication) {
        byte[] pdfBytes = invoiceService.generateReceiptPdf(id, receiptNumber, authentication.getName());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.inline().filename("Receipt-" + receiptNumber + ".pdf").build());
        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }

    @PostMapping("/offline-settlement")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<OfflineSettlementReceiptDTO> offlineSettlement(
            @Valid @RequestBody OfflineSettlementRequest request,
            Authentication authentication) {
        OfflineSettlementReceiptDTO response = offlineSettlementService.settleOfflinePayment(authentication.getName(), request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/receipts/disputes")
    public ResponseEntity<DisputeResponseDTO> raiseDispute(
            @Valid @RequestBody DisputeCreateRequest request,
            Authentication authentication) {
        DisputeResponseDTO response = offlineSettlementService.raiseDispute(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/receipts/disputes")
    public ResponseEntity<List<DisputeResponseDTO>> getDisputes(Authentication authentication) {
        List<DisputeResponseDTO> list = offlineSettlementService.getDisputes(authentication.getName());
        return ResponseEntity.ok(list);
    }

    @PatchMapping("/receipts/disputes/{id}/resolve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DisputeResponseDTO> resolveDispute(
            @PathVariable("id") Long disputeId,
            @Valid @RequestBody DisputeResolveRequest request,
            Authentication authentication) {
        DisputeResponseDTO response = offlineSettlementService.resolveDispute(authentication.getName(), disputeId, request);
        return ResponseEntity.ok(response);
    }
}
