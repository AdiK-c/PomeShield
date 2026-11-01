package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.dto.marketplace.AdminPaymentSummaryDTO;
import com.pomegranate.backend.service.marketplace.payment.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/payments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPaymentController {

    private final PaymentService paymentService;

    public AdminPaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping
    public ResponseEntity<AdminPaymentSummaryDTO> getAdminPayments(
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status) {
        AdminPaymentSummaryDTO summary = paymentService.getAdminPaymentSummary(search, status);
        return ResponseEntity.ok(summary);
    }
}
