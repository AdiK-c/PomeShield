package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.dto.marketplace.ProductCategoryResponse;
import com.pomegranate.backend.dto.marketplace.ProductResponse;
import com.pomegranate.backend.service.marketplace.CatalogService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/categories")
    public ResponseEntity<List<ProductCategoryResponse>> getAllCategories() {
        return ResponseEntity.ok(catalogService.getAllCategories());
    }

    @GetMapping("/products")
    public ResponseEntity<Page<ProductResponse>> getProducts(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String crop,
            @RequestParam(required = false) String targetDisease,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "brandName", direction = Sort.Direction.ASC) Pageable pageable) {

        return ResponseEntity.ok(catalogService.getProducts(category, crop, targetDisease, search, pageable));
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(catalogService.getProductById(id));
    }

    @GetMapping("/admin/products")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<ProductResponse>> getAdminProducts(
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "brandName", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(catalogService.getProductsForAdmin(active, category, search, pageable));
    }

    @PatchMapping("/admin/products/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProductResponse> toggleProductStatus(
            @PathVariable Long id,
            @RequestParam boolean active,
            Authentication authentication) {
        return ResponseEntity.ok(catalogService.toggleProductStatus(id, active, authentication.getName()));
    }
}
