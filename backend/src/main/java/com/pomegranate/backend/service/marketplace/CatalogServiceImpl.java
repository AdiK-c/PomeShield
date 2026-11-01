package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.ProductCategoryResponse;
import com.pomegranate.backend.dto.marketplace.ProductCreateRequest;
import com.pomegranate.backend.dto.marketplace.ProductLabelInstructionDto;
import com.pomegranate.backend.dto.marketplace.ProductResponse;
import com.pomegranate.backend.dto.marketplace.ProductUpdateRequest;
import com.pomegranate.backend.entity.Role;
import com.pomegranate.backend.entity.User;
import com.pomegranate.backend.entity.marketplace.Product;
import com.pomegranate.backend.entity.marketplace.ProductCategory;
import com.pomegranate.backend.entity.marketplace.ProductLabelInstruction;
import com.pomegranate.backend.entity.marketplace.Seller;
import com.pomegranate.backend.entity.marketplace.SellerCategoryAuthorization;
import com.pomegranate.backend.exception.ForbiddenException;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.repository.marketplace.ProductCategoryRepository;
import com.pomegranate.backend.repository.marketplace.ProductRepository;
import com.pomegranate.backend.repository.marketplace.SellerCategoryAuthorizationRepository;
import com.pomegranate.backend.repository.marketplace.SellerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CatalogServiceImpl implements CatalogService {

    private static final Logger log = LoggerFactory.getLogger(CatalogServiceImpl.class);

    private final ProductRepository productRepository;
    private final ProductCategoryRepository categoryRepository;
    private final SellerRepository sellerRepository;
    private final SellerCategoryAuthorizationRepository authorizationRepository;
    private final UserRepository userRepository;

    public CatalogServiceImpl(ProductRepository productRepository,
                              ProductCategoryRepository categoryRepository,
                              SellerRepository sellerRepository,
                              SellerCategoryAuthorizationRepository authorizationRepository,
                              UserRepository userRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.sellerRepository = sellerRepository;
        this.authorizationRepository = authorizationRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> getProducts(String category, String crop, String targetDisease, String search, Pageable pageable) {
        String cleanCategory = (category != null && !category.isBlank()) ? category.trim().toLowerCase() : null;
        String cleanCrop = (crop != null && !crop.isBlank()) ? crop.trim().toLowerCase() : null;
        String cleanDisease = (targetDisease != null && !targetDisease.isBlank()) ? "%" + targetDisease.trim().toLowerCase() + "%" : null;
        String cleanSearch = (search != null && !search.isBlank()) ? "%" + search.trim().toLowerCase() + "%" : null;

        Page<Product> products = productRepository.findProductsWithFilters(
                cleanCategory, cleanCrop, cleanDisease, cleanSearch, pageable
        );
        return products.map(ProductResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + id));

        if (!product.isActive() && !isCallerAdmin()) {
            throw new ResourceNotFoundException("Product not found with ID: " + id);
        }

        return ProductResponse.fromEntity(product);
    }

    private boolean isCallerAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductCategoryResponse> getAllCategories() {
        return categoryRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(ProductCategoryResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ProductResponse createProduct(ProductCreateRequest request, String username) {
        User user = getUserByUsername(username);
        ProductCategory category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Product category not found with ID: " + request.getCategoryId()));

        Seller seller = null;
        boolean isAdmin = user.getRole() == Role.ROLE_ADMIN;

        if (!isAdmin) {
            seller = sellerRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new ForbiddenException("User does not have an active seller profile"));

            if (!seller.isActive()) {
                throw new ForbiddenException("Seller profile is suspended or inactive");
            }

            // Regulatory category authorization check
            if (category.isRequiresStatutoryLicense()) {
                SellerCategoryAuthorization auth = authorizationRepository
                        .findBySellerIdAndCategoryId(seller.getId(), category.getId())
                        .orElseThrow(() -> new ForbiddenException("Seller is not licensed to list products in category: " + category.getName()));

                if (!auth.isActive()) {
                    throw new ForbiddenException("Seller authorization for category " + category.getName() + " is inactive");
                }

                if (auth.getLicense() != null && auth.getLicense().getValidUntil().isBefore(LocalDate.now())) {
                    throw new ForbiddenException("Seller license for category " + category.getName() + " has expired on " + auth.getLicense().getValidUntil());
                }
            }
        }

        Product product = new Product();
        product.setCategory(category);
        product.setSeller(seller);
        product.setBrandName(request.getBrandName().trim());
        product.setGenericChemicalName(request.getGenericChemicalName().trim());
        product.setManufacturer(request.getManufacturer().trim());
        product.setRegulatoryRegistrationNumber(request.getRegulatoryRegistrationNumber() != null ? request.getRegulatoryRegistrationNumber().trim() : null);
        product.setTargetCrop(request.getTargetCrop() != null ? request.getTargetCrop().trim() : "Pomegranate");
        product.setToxicityClassification(request.getToxicityClassification());
        product.setRequiresPrescription(request.isRequiresPrescription());
        product.setStandardPackSize(request.getStandardPackSize().trim());
        product.setDescription(request.getDescription());
        product.setImageUrl(request.getImageUrl());
        product.setFeatured(request.isFeatured());
        product.setActive(true);
        product.setCreatedAt(Instant.now());
        product.setUpdatedAt(Instant.now());

        if (request.getLabelInstructions() != null) {
            for (ProductLabelInstructionDto dto : request.getLabelInstructions()) {
                ProductLabelInstruction instruction = dto.toEntity();
                product.addLabelInstruction(instruction);
            }
        }

        Product saved = productRepository.save(product);
        log.info("Product #{} ('{}') created by '{}'", saved.getId(), saved.getBrandName(), username);
        return ProductResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(Long productId, ProductUpdateRequest request, String username) {
        User user = getUserByUsername(username);
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + productId));

        boolean isAdmin = user.getRole() == Role.ROLE_ADMIN;

        // IDOR ownership defense
        if (!isAdmin) {
            if (product.getSeller() == null || !product.getSeller().getUser().getId().equals(user.getId())) {
                throw new ForbiddenException("Access denied: You do not own this product");
            }
        }

        if (request.getCategoryId() != null && !request.getCategoryId().equals(product.getCategory().getId())) {
            ProductCategory newCategory = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product category not found with ID: " + request.getCategoryId()));

            if (!isAdmin && newCategory.isRequiresStatutoryLicense()) {
                Seller seller = product.getSeller();
                SellerCategoryAuthorization auth = authorizationRepository
                        .findBySellerIdAndCategoryId(seller.getId(), newCategory.getId())
                        .orElseThrow(() -> new ForbiddenException("Seller is not licensed to list products in category: " + newCategory.getName()));

                if (!auth.isActive() || (auth.getLicense() != null && auth.getLicense().getValidUntil().isBefore(LocalDate.now()))) {
                    throw new ForbiddenException("Seller does not possess an active statutory license for category: " + newCategory.getName());
                }
            }
            product.setCategory(newCategory);
        }

        if (request.getBrandName() != null && !request.getBrandName().isBlank()) {
            product.setBrandName(request.getBrandName().trim());
        }
        if (request.getGenericChemicalName() != null && !request.getGenericChemicalName().isBlank()) {
            product.setGenericChemicalName(request.getGenericChemicalName().trim());
        }
        if (request.getManufacturer() != null && !request.getManufacturer().isBlank()) {
            product.setManufacturer(request.getManufacturer().trim());
        }
        if (request.getRegulatoryRegistrationNumber() != null) {
            product.setRegulatoryRegistrationNumber(request.getRegulatoryRegistrationNumber().trim());
        }
        if (request.getTargetCrop() != null && !request.getTargetCrop().isBlank()) {
            product.setTargetCrop(request.getTargetCrop().trim());
        }
        if (request.getToxicityClassification() != null) {
            product.setToxicityClassification(request.getToxicityClassification());
        }
        if (request.getRequiresPrescription() != null) {
            product.setRequiresPrescription(request.getRequiresPrescription());
        }
        if (request.getStandardPackSize() != null && !request.getStandardPackSize().isBlank()) {
            product.setStandardPackSize(request.getStandardPackSize().trim());
        }
        if (request.getDescription() != null) {
            product.setDescription(request.getDescription().trim());
        }
        if (request.getImageUrl() != null) {
            product.setImageUrl(request.getImageUrl().trim());
        }
        if (request.getFeatured() != null) {
            product.setFeatured(request.getFeatured());
        }
        if (request.getActive() != null) {
            product.setActive(request.getActive());
        }

        if (request.getLabelInstructions() != null) {
            product.getLabelInstructions().clear();
            for (ProductLabelInstructionDto dto : request.getLabelInstructions()) {
                ProductLabelInstruction instruction = dto.toEntity();
                product.addLabelInstruction(instruction);
            }
        }

        product.setUpdatedAt(Instant.now());
        Product saved = productRepository.save(product);
        log.info("Product #{} updated by '{}'", saved.getId(), username);
        return ProductResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> getProductsForAdmin(Boolean active, String category, String search, Pageable pageable) {
        String cleanCategory = (category != null && !category.isBlank()) ? category.trim().toLowerCase() : null;
        String cleanSearch = (search != null && !search.isBlank()) ? "%" + search.trim().toLowerCase() + "%" : null;

        Page<Product> products = productRepository.findAllProductsAdminWithFilters(
                active, cleanCategory, null, null, cleanSearch, pageable
        );
        return products.map(ProductResponse::fromEntity);
    }

    @Override
    @Transactional
    public ProductResponse toggleProductStatus(Long productId, boolean active, String adminUsername) {
        User admin = getUserByUsername(adminUsername);
        if (admin.getRole() != Role.ROLE_ADMIN) {
            throw new ForbiddenException("Only administrators can toggle product status");
        }
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + productId));
        product.setActive(active);
        product.setUpdatedAt(Instant.now());
        Product saved = productRepository.save(product);
        log.info("Product ID {} ('{}') status changed to active={} by admin '{}'",
                saved.getId(), saved.getBrandName(), active, adminUsername);
        return ProductResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public void deleteProduct(Long productId, String username) {
        User user = getUserByUsername(username);
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + productId));

        if (user.getRole() != Role.ROLE_ADMIN) {
            if (product.getSeller() == null || !product.getSeller().getUser().getId().equals(user.getId())) {
                throw new ForbiddenException("Access denied: You do not own this product");
            }
        }

        productRepository.delete(product);
        log.info("Product #{} deleted by '{}'", productId, username);
    }

    private User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .or(() -> userRepository.findByEmail(username))
                .orElseThrow(() -> new ResourceNotFoundException("User not found with username: " + username));
    }
}
