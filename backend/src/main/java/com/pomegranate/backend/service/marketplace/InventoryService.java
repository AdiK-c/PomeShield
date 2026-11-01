package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.InventoryStockUpdateRequest;
import com.pomegranate.backend.dto.marketplace.SellerInventoryItemRequest;
import com.pomegranate.backend.dto.marketplace.SellerInventoryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface InventoryService {
    Page<SellerInventoryResponse> getSellerInventory(String sellerUsername, Pageable pageable);
    SellerInventoryResponse getInventoryItem(Long inventoryId, String sellerUsername);
    SellerInventoryResponse addInventoryItem(SellerInventoryItemRequest request, String sellerUsername);
    SellerInventoryResponse updateInventoryItem(Long inventoryId, InventoryStockUpdateRequest request, String sellerUsername);
    void deleteInventoryItem(Long inventoryId, String sellerUsername);
}
