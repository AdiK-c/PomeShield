package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.dto.marketplace.FarmerConsentResponse;
import com.pomegranate.backend.dto.marketplace.TreatmentRequestResponse;
import com.pomegranate.backend.entity.marketplace.TreatmentRequestStatus;
import com.pomegranate.backend.service.marketplace.TreatmentRequestService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/treatment-requests")
@PreAuthorize("hasRole('ADMIN')")
public class AdminTreatmentRequestController {

    private final TreatmentRequestService treatmentRequestService;

    public AdminTreatmentRequestController(TreatmentRequestService treatmentRequestService) {
        this.treatmentRequestService = treatmentRequestService;
    }

    @GetMapping
    public ResponseEntity<Page<TreatmentRequestResponse>> getAllTreatmentRequests(
            @RequestParam(value = "status", required = false) TreatmentRequestStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<TreatmentRequestResponse> page = treatmentRequestService.getAllRequestsForAdmin(status, pageable);
        return ResponseEntity.ok(page);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TreatmentRequestResponse> getTreatmentRequestById(@PathVariable("id") Long id) {
        TreatmentRequestResponse response = treatmentRequestService.getRequestByIdForAdmin(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/consents")
    public ResponseEntity<List<FarmerConsentResponse>> getConsentAuditHistory(@PathVariable("id") Long id) {
        List<FarmerConsentResponse> history = treatmentRequestService.getConsentHistoryForAdmin(id);
        return ResponseEntity.ok(history);
    }
}
