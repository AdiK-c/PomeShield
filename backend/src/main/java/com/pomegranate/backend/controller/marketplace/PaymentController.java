package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.dto.marketplace.*;
import com.pomegranate.backend.service.marketplace.payment.PaymentService;
import com.pomegranate.backend.service.marketplace.payment.RefundService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final RefundService refundService;

    public PaymentController(PaymentService paymentService, RefundService refundService) {
        this.paymentService = paymentService;
        this.refundService = refundService;
    }

    @PostMapping("/initiate")
    public ResponseEntity<PaymentInitiateResponse> initiatePayment(
            @Valid @RequestBody PaymentInitiateRequest request,
            Authentication authentication) {
        PaymentInitiateResponse response = paymentService.initiatePayment(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/verify")
    public ResponseEntity<PaymentVerifyResponse> verifyPayment(
            @Valid @RequestBody PaymentVerifyRequest request,
            Authentication authentication) {
        PaymentVerifyResponse response = paymentService.verifyPayment(authentication.getName(), request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/my-payments")
    public ResponseEntity<List<PaymentAttemptDTO>> getMyPayments(Authentication authentication) {
        return ResponseEntity.ok(paymentService.getMyPayments(authentication.getName()));
    }

    @GetMapping("/{paymentAttemptId}")
    public ResponseEntity<PaymentAttemptDTO> getPaymentById(
            @PathVariable("paymentAttemptId") Long paymentAttemptId,
            Authentication authentication) {
        return ResponseEntity.ok(paymentService.getPaymentById(paymentAttemptId, authentication.getName()));
    }

    @GetMapping("/by-order/{orderId}")
    public ResponseEntity<PaymentAttemptDTO> getPaymentByOrderId(
            @PathVariable("orderId") Long orderId,
            Authentication authentication) {
        return ResponseEntity.ok(paymentService.getPaymentByOrderId(orderId, authentication.getName()));
    }

    @GetMapping("/admin/overview")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AdminPaymentSummaryDTO> getAdminPaymentOverview(
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status) {
        return ResponseEntity.ok(paymentService.getAdminPaymentSummary(search, status));
    }

    @PostMapping("/webhook/{gatewayName}")
    public ResponseEntity<Void> handleWebhook(
            @PathVariable("gatewayName") String gatewayName,
            @RequestBody String rawBody,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String razorpaySig,
            @RequestHeader(value = "X-Webhook-Signature", required = false) String genericSig) {

        String sig = razorpaySig != null ? razorpaySig : genericSig;
        paymentService.handleWebhook(gatewayName.toUpperCase(), rawBody, sig);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/refunds")
    public ResponseEntity<RefundResponseDTO> initiateRefund(
            @Valid @RequestBody RefundRequestDTO request,
            Authentication authentication) {
        RefundResponseDTO response = refundService.initiateRefund(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{paymentAttemptId}/refunds")
    public ResponseEntity<List<RefundResponseDTO>> getRefunds(
            @PathVariable("paymentAttemptId") Long paymentAttemptId,
            Authentication authentication) {
        List<RefundResponseDTO> refunds = refundService.getRefundsForPayment(paymentAttemptId, authentication.getName());
        return ResponseEntity.ok(refunds);
    }
}
