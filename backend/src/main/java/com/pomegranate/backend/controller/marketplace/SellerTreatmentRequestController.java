package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.dto.marketplace.SellerMatchResponse;
import com.pomegranate.backend.dto.marketplace.SellerRespondMatchRequest;
import com.pomegranate.backend.dto.marketplace.SellerTreatmentRequestDetailResponse;
import com.pomegranate.backend.dto.marketplace.SellerTreatmentRequestSummaryResponse;
import com.pomegranate.backend.service.marketplace.TreatmentRequestService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/seller/requests")
@PreAuthorize("hasRole('SELLER')")
public class SellerTreatmentRequestController {

    private final TreatmentRequestService treatmentRequestService;

    public SellerTreatmentRequestController(TreatmentRequestService treatmentRequestService) {
        this.treatmentRequestService = treatmentRequestService;
    }

    private String getClientIp(HttpServletRequest request) {
        String xf = request.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isBlank()) {
            return xf.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    @GetMapping
    public ResponseEntity<Page<SellerTreatmentRequestSummaryResponse>> getMatchedRequests(
            @PageableDefault(size = 20) Pageable pageable,
            Authentication authentication) {
        Page<SellerTreatmentRequestSummaryResponse> page = treatmentRequestService
                .getMatchedRequestsForSeller(authentication.getName(), pageable);
        return ResponseEntity.ok(page);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SellerTreatmentRequestDetailResponse> getRequestDetails(
            @PathVariable("id") Long id,
            HttpServletRequest servletRequest,
            Authentication authentication) {
        String clientIp = getClientIp(servletRequest);
        SellerTreatmentRequestDetailResponse response = treatmentRequestService
                .getRequestDetailForSeller(id, authentication.getName(), clientIp);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/respond")
    public ResponseEntity<SellerMatchResponse> respondToRequest(
            @PathVariable("id") Long id,
            @Valid @RequestBody SellerRespondMatchRequest request,
            Authentication authentication) {
        SellerMatchResponse response = treatmentRequestService
                .respondToRequest(id, request, authentication.getName());
        return ResponseEntity.ok(response);
    }
}
