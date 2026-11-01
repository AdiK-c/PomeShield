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
