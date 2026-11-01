package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.ProductCategoryResponse;
import com.pomegranate.backend.dto.marketplace.ProductCreateRequest;
import com.pomegranate.backend.dto.marketplace.ProductResponse;
import com.pomegranate.backend.dto.marketplace.ProductUpdateRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CatalogService {
    Page<ProductResponse> getProducts(String category, String crop, String targetDisease, String search, Pageable pageable);
    ProductResponse getProductById(Long id);
    List<ProductCategoryResponse> getAllCategories();
    ProductResponse createProduct(ProductCreateRequest request, String username);
    ProductResponse updateProduct(Long productId, ProductUpdateRequest request, String username);
    void deleteProduct(Long productId, String username);
    Page<ProductResponse> getProductsForAdmin(Boolean active, String category, String search, Pageable pageable);
    ProductResponse toggleProductStatus(Long productId, boolean active, String adminUsername);
}
