package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.dto.marketplace.AcceptRevisionRequest;
import com.pomegranate.backend.dto.marketplace.AppendRevisionRequest;
import com.pomegranate.backend.dto.marketplace.CreateQuotationDraftRequest;
import com.pomegranate.backend.dto.marketplace.QuotationDTO;
import com.pomegranate.backend.service.marketplace.QuotationAcceptanceService;
import com.pomegranate.backend.service.marketplace.QuotationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/quotations")
public class QuotationController {

    private final QuotationService quotationService;
    private final QuotationAcceptanceService quotationAcceptanceService;

    public QuotationController(QuotationService quotationService,
                               QuotationAcceptanceService quotationAcceptanceService) {
        this.quotationService = quotationService;
        this.quotationAcceptanceService = quotationAcceptanceService;
    }

    @PostMapping("/seller/draft")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<QuotationDTO> createDraft(
            @Valid @RequestBody CreateQuotationDraftRequest request,
            Authentication authentication) {
        QuotationDTO dto = quotationService.createDraftQuotation(authentication.getName(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    @PostMapping("/seller/{id}/revisions")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<QuotationDTO> appendRevision(
            @PathVariable("id") Long id,
            @Valid @RequestBody AppendRevisionRequest request,
            Authentication authentication) {
        QuotationDTO dto = quotationService.appendRevision(authentication.getName(), id, request);
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/seller/{id}/submit")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<QuotationDTO> submitQuotation(
            @PathVariable("id") Long id,
            Authentication authentication) {
        QuotationDTO dto = quotationService.submitQuotation(authentication.getName(), id);
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/seller/{id}/withdraw")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<QuotationDTO> withdrawQuotation(
            @PathVariable("id") Long id,
            Authentication authentication) {
        QuotationDTO dto = quotationService.withdrawQuotation(authentication.getName(), id);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/seller")
    @PreAuthorize("hasRole('SELLER')")
    public ResponseEntity<List<QuotationDTO>> getSellerQuotations(Authentication authentication) {
        List<QuotationDTO> list = quotationService.getQuotationsForSeller(authentication.getName());
        return ResponseEntity.ok(list);
    }

    @GetMapping("/farmer")
    public ResponseEntity<List<QuotationDTO>> getFarmerQuotations(Authentication authentication) {
        List<QuotationDTO> list = quotationService.getQuotationsForFarmer(authentication.getName());
        return ResponseEntity.ok(list);
    }

    @PostMapping("/farmer/{id}/accept")
    public ResponseEntity<QuotationDTO> acceptRevision(
            @PathVariable("id") Long id,
            @Valid @RequestBody AcceptRevisionRequest request,
            Authentication authentication) {
        QuotationDTO dto = quotationAcceptanceService.acceptQuotationRevision(authentication.getName(), id, request.getRevisionNumber());
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/{id}")
    public ResponseEntity<QuotationDTO> getQuotationById(
            @PathVariable("id") Long id,
            Authentication authentication) {
        QuotationDTO dto = quotationService.getQuotationById(id, authentication.getName());
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/treatment-request/{treatmentRequestId}")
    public ResponseEntity<List<QuotationDTO>> getByTreatmentRequest(
            @PathVariable("treatmentRequestId") Long treatmentRequestId,
            Authentication authentication) {
        List<QuotationDTO> list = quotationService.getQuotationsForTreatmentRequest(treatmentRequestId, authentication.getName());
        return ResponseEntity.ok(list);
    }
}
