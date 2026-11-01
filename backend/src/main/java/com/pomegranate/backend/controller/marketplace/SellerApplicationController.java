package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.dto.marketplace.SellerApplicationRequest;
import com.pomegranate.backend.dto.marketplace.SellerApplicationResponse;
import com.pomegranate.backend.dto.marketplace.SellerLicenseResponse;
import com.pomegranate.backend.dto.marketplace.SellerLicenseUploadRequest;
import com.pomegranate.backend.service.marketplace.SellerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/sellers")
public class SellerApplicationController {

    private final SellerService sellerService;

    public SellerApplicationController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    @PostMapping("/apply")
    @PreAuthorize("hasRole('FARMER')")
    public ResponseEntity<SellerApplicationResponse> submitApplication(
            @Valid @RequestBody SellerApplicationRequest request,
            Authentication authentication) {
        SellerApplicationResponse response = sellerService.submitApplication(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping(value = "/applications/{applicationId}/licenses", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SellerLicenseResponse> uploadLicense(
            @PathVariable("applicationId") Long applicationId,
            @Valid @ModelAttribute SellerLicenseUploadRequest request,
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {
        SellerLicenseResponse response = sellerService.uploadLicense(
                applicationId, request, file, authentication.getName()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/applications/me")
    public ResponseEntity<SellerApplicationResponse> getMyApplication(Authentication authentication) {
        SellerApplicationResponse response = sellerService.getMyApplication(authentication.getName());
        return ResponseEntity.ok(response);
    }
}
