package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.dto.marketplace.ProductCreateRequest;
import com.pomegranate.backend.dto.marketplace.ProductResponse;
import com.pomegranate.backend.dto.marketplace.ProductUpdateRequest;
import com.pomegranate.backend.service.marketplace.CatalogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/seller/products")
@PreAuthorize("hasRole('SELLER')")
public class SellerProductController {

    private final CatalogService catalogService;

    public SellerProductController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @Valid @RequestBody ProductCreateRequest request,
            Authentication authentication) {
        ProductResponse response = catalogService.createProduct(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductUpdateRequest request,
            Authentication authentication) {
        ProductResponse response = catalogService.updateProduct(id, request, authentication.getName());
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(
            @PathVariable Long id,
            Authentication authentication) {
        catalogService.deleteProduct(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
