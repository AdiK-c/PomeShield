package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.dto.marketplace.AdminReviewRequest;
import com.pomegranate.backend.dto.marketplace.SellerApplicationResponse;
import com.pomegranate.backend.dto.marketplace.SellerProfileResponse;
import com.pomegranate.backend.dto.marketplace.UpdateSellerStatusRequest;
import com.pomegranate.backend.entity.marketplace.ApplicationStatus;
import com.pomegranate.backend.service.marketplace.SellerService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSellerController {

    private final SellerService sellerService;

    public AdminSellerController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    @GetMapping("/seller-applications")
    public ResponseEntity<Page<SellerApplicationResponse>> getSellerApplications(
            @RequestParam(value = "status", required = false) ApplicationStatus status,
            @RequestParam(value = "district", required = false) String district,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<SellerApplicationResponse> page = sellerService.getApplicationsForAdmin(status, district, pageable);
        return ResponseEntity.ok(page);
    }

    @GetMapping("/seller-applications/{applicationId}")
    public ResponseEntity<SellerApplicationResponse> getSellerApplicationById(
            @PathVariable("applicationId") Long applicationId) {
        SellerApplicationResponse response = sellerService.getApplicationByIdForAdmin(applicationId);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/seller-applications/{applicationId}/review")
    public ResponseEntity<SellerApplicationResponse> reviewSellerApplication(
            @PathVariable("applicationId") Long applicationId,
            @Valid @RequestBody AdminReviewRequest request,
            Authentication authentication) {
        SellerApplicationResponse response = sellerService.reviewApplication(
                applicationId, request, authentication.getName()
        );
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/sellers/{sellerId}/status")
    public ResponseEntity<SellerProfileResponse> updateSellerStatus(
            @PathVariable("sellerId") Long sellerId,
            @Valid @RequestBody UpdateSellerStatusRequest request,
            Authentication authentication) {
        SellerProfileResponse response = sellerService.updateSellerStatus(
                sellerId, request.getActive(), authentication.getName()
        );
        return ResponseEntity.ok(response);
    }
}
