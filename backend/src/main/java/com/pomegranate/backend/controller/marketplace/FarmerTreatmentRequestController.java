package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.dto.marketplace.*;
import com.pomegranate.backend.service.marketplace.TreatmentRequestService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/treatment-requests")
public class FarmerTreatmentRequestController {

    private final TreatmentRequestService treatmentRequestService;

    public FarmerTreatmentRequestController(TreatmentRequestService treatmentRequestService) {
        this.treatmentRequestService = treatmentRequestService;
    }

    private String getClientIp(HttpServletRequest request) {
        String xf = request.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isBlank()) {
            return xf.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    @PostMapping
    public ResponseEntity<TreatmentRequestResponse> createTreatmentRequest(
            @Valid @RequestBody TreatmentRequestCreateRequest request,
            Authentication authentication) {
        TreatmentRequestResponse response = treatmentRequestService.createTreatmentRequest(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<Page<TreatmentRequestResponse>> getMyTreatmentRequests(
            @PageableDefault(size = 20) Pageable pageable,
            Authentication authentication) {
        Page<TreatmentRequestResponse> page = treatmentRequestService.getFarmerRequests(authentication.getName(), pageable);
        return ResponseEntity.ok(page);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TreatmentRequestResponse> getTreatmentRequestById(
            @PathVariable("id") Long id,
            Authentication authentication) {
        TreatmentRequestResponse response = treatmentRequestService.getFarmerRequestById(id, authentication.getName());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/matches")
    public ResponseEntity<List<SellerMatchResponse>> getMatchedSellers(
            @PathVariable("id") Long id,
            Authentication authentication) {
        List<SellerMatchResponse> matches = treatmentRequestService.getMatchedSellersForRequest(id, authentication.getName());
        return ResponseEntity.ok(matches);
    }

    @PostMapping("/{id}/consent")
    public ResponseEntity<TreatmentRequestResponse> grantConsent(
            @PathVariable("id") Long id,
            @Valid @RequestBody FarmerConsentGrantRequest request,
            HttpServletRequest servletRequest,
            Authentication authentication) {
        String clientIp = getClientIp(servletRequest);
        TreatmentRequestResponse response = treatmentRequestService.grantConsent(id, request, authentication.getName(), clientIp);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/consent/revoke")
    public ResponseEntity<TreatmentRequestResponse> revokeConsent(
            @PathVariable("id") Long id,
            @RequestBody(required = false) FarmerConsentRevokeRequest request,
            HttpServletRequest servletRequest,
            Authentication authentication) {
        String clientIp = getClientIp(servletRequest);
        TreatmentRequestResponse response = treatmentRequestService.revokeConsent(id, request, authentication.getName(), clientIp);
        return ResponseEntity.ok(response);
    }
}
