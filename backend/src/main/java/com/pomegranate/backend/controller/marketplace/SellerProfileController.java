package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.dto.marketplace.SellerDashboardDTO;
import com.pomegranate.backend.dto.marketplace.SellerProfileResponse;
import com.pomegranate.backend.service.marketplace.SellerService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/seller")
@PreAuthorize("hasRole('SELLER')")
public class SellerProfileController {

    private final SellerService sellerService;

    public SellerProfileController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    @GetMapping("/profile")
    public ResponseEntity<SellerProfileResponse> getProfile(Authentication authentication) {
        SellerProfileResponse profile = sellerService.getSellerProfile(authentication.getName());
        return ResponseEntity.ok(profile);
    }

    @GetMapping("/dashboard")
    public ResponseEntity<SellerDashboardDTO> getDashboard(Authentication authentication) {
        SellerDashboardDTO dashboard = sellerService.getSellerDashboard(authentication.getName());
        return ResponseEntity.ok(dashboard);
    }
}
