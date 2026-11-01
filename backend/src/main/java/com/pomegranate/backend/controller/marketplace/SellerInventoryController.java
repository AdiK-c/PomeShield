package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.dto.marketplace.InventoryStockUpdateRequest;
import com.pomegranate.backend.dto.marketplace.SellerInventoryItemRequest;
import com.pomegranate.backend.dto.marketplace.SellerInventoryResponse;
import com.pomegranate.backend.service.marketplace.InventoryService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/seller/inventory")
@PreAuthorize("hasRole('SELLER')")
public class SellerInventoryController {

    private final InventoryService inventoryService;

    public SellerInventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public ResponseEntity<Page<SellerInventoryResponse>> getInventory(
            @PageableDefault(size = 20, sort = "lastStockUpdatedAt", direction = Sort.Direction.DESC) Pageable pageable,
            Authentication authentication) {
        Page<SellerInventoryResponse> page = inventoryService.getSellerInventory(authentication.getName(), pageable);
        return ResponseEntity.ok(page);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SellerInventoryResponse> getInventoryItem(
            @PathVariable Long id,
            Authentication authentication) {
        SellerInventoryResponse item = inventoryService.getInventoryItem(id, authentication.getName());
        return ResponseEntity.ok(item);
    }

    @PostMapping
    public ResponseEntity<SellerInventoryResponse> addInventoryItem(
            @Valid @RequestBody SellerInventoryItemRequest request,
            Authentication authentication) {
        SellerInventoryResponse response = inventoryService.addInventoryItem(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SellerInventoryResponse> updateInventoryItem(
            @PathVariable Long id,
            @Valid @RequestBody InventoryStockUpdateRequest request,
            Authentication authentication) {
        SellerInventoryResponse response = inventoryService.updateInventoryItem(id, request, authentication.getName());
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInventoryItem(
            @PathVariable Long id,
            Authentication authentication) {
        inventoryService.deleteInventoryItem(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
