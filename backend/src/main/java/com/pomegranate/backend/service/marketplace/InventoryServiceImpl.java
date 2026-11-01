package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.InventoryStockUpdateRequest;
import com.pomegranate.backend.dto.marketplace.SellerInventoryItemRequest;
import com.pomegranate.backend.dto.marketplace.SellerInventoryResponse;
import com.pomegranate.backend.entity.User;
import com.pomegranate.backend.entity.marketplace.Product;
import com.pomegranate.backend.entity.marketplace.ProductCategory;
import com.pomegranate.backend.entity.marketplace.Seller;
import com.pomegranate.backend.entity.marketplace.SellerCategoryAuthorization;
import com.pomegranate.backend.entity.marketplace.SellerInventory;
import com.pomegranate.backend.exception.BadRequestException;
import com.pomegranate.backend.exception.ForbiddenException;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.repository.marketplace.ProductRepository;
import com.pomegranate.backend.repository.marketplace.SellerCategoryAuthorizationRepository;
import com.pomegranate.backend.repository.marketplace.SellerInventoryRepository;
import com.pomegranate.backend.repository.marketplace.SellerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Service
public class InventoryServiceImpl implements InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryServiceImpl.class);

    private final SellerInventoryRepository inventoryRepository;
    private final SellerRepository sellerRepository;
    private final ProductRepository productRepository;
    private final SellerCategoryAuthorizationRepository authorizationRepository;
    private final UserRepository userRepository;

    public InventoryServiceImpl(SellerInventoryRepository inventoryRepository,
                                SellerRepository sellerRepository,
                                ProductRepository productRepository,
                                SellerCategoryAuthorizationRepository authorizationRepository,
                                UserRepository userRepository) {
        this.inventoryRepository = inventoryRepository;
        this.sellerRepository = sellerRepository;
        this.productRepository = productRepository;
        this.authorizationRepository = authorizationRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SellerInventoryResponse> getSellerInventory(String sellerUsername, Pageable pageable) {
        Seller seller = getSellerByUsername(sellerUsername);
        return inventoryRepository.findBySellerId(seller.getId(), pageable)
                .map(SellerInventoryResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public SellerInventoryResponse getInventoryItem(Long inventoryId, String sellerUsername) {
        Seller seller = getSellerByUsername(sellerUsername);
        SellerInventory inventory = inventoryRepository.findById(inventoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory item not found with ID: " + inventoryId));

        if (!inventory.getSeller().getId().equals(seller.getId())) {
            throw new ForbiddenException("Access denied: You do not own this inventory item");
        }

        return SellerInventoryResponse.fromEntity(inventory);
    }

    @Override
    @Transactional
    public SellerInventoryResponse addInventoryItem(SellerInventoryItemRequest request, String sellerUsername) {
        Seller seller = getSellerByUsername(sellerUsername);
        if (!seller.isActive()) {
            throw new ForbiddenException("Seller profile is suspended or inactive");
        }

        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + request.getProductId()));

        if (!product.isActive()) {
            throw new BadRequestException("Cannot add inactive product to inventory");
        }

        // Price constraints
        if (request.getSellingPriceInr().compareTo(BigDecimal.ZERO) <= 0 || request.getMrpInr().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Selling price and MRP must both be greater than zero");
        }
        if (request.getSellingPriceInr().compareTo(request.getMrpInr()) > 0) {
            throw new BadRequestException("Selling price (₹" + request.getSellingPriceInr() + ") cannot exceed MRP (₹" + request.getMrpInr() + ")");
        }

        // Stock quantity constraint
        if (request.getStockQuantity() < 0) {
            throw new BadRequestException("Stock quantity cannot be negative");
        }

        // Category statutory authorization guard
        ProductCategory category = product.getCategory();
        if (category != null && category.isRequiresStatutoryLicense()) {
            SellerCategoryAuthorization auth = authorizationRepository
                    .findBySellerIdAndCategoryId(seller.getId(), category.getId())
                    .orElseThrow(() -> new ForbiddenException("Seller is not licensed to stock " + category.getName()));

            if (!auth.isActive()) {
                throw new ForbiddenException("Seller authorization for category " + category.getName() + " is inactive");
            }

            if (auth.getLicense() != null && auth.getLicense().getValidUntil().isBefore(LocalDate.now())) {
                throw new ForbiddenException("Seller license for category " + category.getName() + " has expired on " + auth.getLicense().getValidUntil());
            }
        }

        // Ensure unique seller-product inventory item
        if (inventoryRepository.findBySellerIdAndProductId(seller.getId(), product.getId()).isPresent()) {
            throw new BadRequestException("Product already exists in seller inventory. Please update the existing inventory entry.");
        }

        SellerInventory inventory = new SellerInventory();
        inventory.setSeller(seller);
        inventory.setProduct(product);
        inventory.setStockQuantity(request.getStockQuantity());
        inventory.setUnitOfMeasure(request.getUnitOfMeasure().trim());
        inventory.setMrpInr(request.getMrpInr());
        inventory.setSellingPriceInr(request.getSellingPriceInr());
        inventory.setBatchNumber(request.getBatchNumber() != null ? request.getBatchNumber().trim() : null);
        inventory.setManufacturingDate(request.getManufacturingDate());
        inventory.setExpiryDate(request.getExpiryDate());
        inventory.setAvailable(request.isAvailable());
        inventory.setLastStockUpdatedAt(Instant.now());

        SellerInventory saved = inventoryRepository.save(inventory);
        log.info("Product #{} added to inventory #{} for seller #{} ('{}')",
                product.getId(), saved.getId(), seller.getId(), seller.getBusinessName());
        return SellerInventoryResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public SellerInventoryResponse updateInventoryItem(Long inventoryId, InventoryStockUpdateRequest request, String sellerUsername) {
        Seller seller = getSellerByUsername(sellerUsername);
        SellerInventory inventory = inventoryRepository.findById(inventoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory item not found with ID: " + inventoryId));

        // IDOR ownership defense
        if (!inventory.getSeller().getId().equals(seller.getId())) {
            throw new ForbiddenException("Access denied: You do not own this inventory item");
        }

        // Optimistic locking verification if client provided version
        if (request.getVersion() != null && !request.getVersion().equals(inventory.getVersion())) {
            throw new org.springframework.orm.ObjectOptimisticLockingFailureException(SellerInventory.class, inventoryId);
        }

        if (request.getStockQuantity() != null) {
            if (request.getStockQuantity() < 0) {
                throw new BadRequestException("Stock quantity cannot be negative");
            }
            inventory.setStockQuantity(request.getStockQuantity());
        }

        BigDecimal newMrp = request.getMrpInr() != null ? request.getMrpInr() : inventory.getMrpInr();
        BigDecimal newSelling = request.getSellingPriceInr() != null ? request.getSellingPriceInr() : inventory.getSellingPriceInr();

        if (newSelling.compareTo(BigDecimal.ZERO) <= 0 || newMrp.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Selling price and MRP must both be greater than zero");
        }
        if (newSelling.compareTo(newMrp) > 0) {
            throw new BadRequestException("Selling price (₹" + newSelling + ") cannot exceed MRP (₹" + newMrp + ")");
        }

        if (request.getMrpInr() != null) {
            inventory.setMrpInr(request.getMrpInr());
        }
        if (request.getSellingPriceInr() != null) {
            inventory.setSellingPriceInr(request.getSellingPriceInr());
        }
        if (request.getBatchNumber() != null) {
            inventory.setBatchNumber(request.getBatchNumber().trim());
        }
        if (request.getExpiryDate() != null) {
            inventory.setExpiryDate(request.getExpiryDate());
        }
        if (request.getAvailable() != null) {
            inventory.setAvailable(request.getAvailable());
        }

        inventory.setLastStockUpdatedAt(Instant.now());
        SellerInventory saved = inventoryRepository.saveAndFlush(inventory);
        log.info("Inventory #{} updated by seller #{}", inventoryId, seller.getId());
        return SellerInventoryResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public void deleteInventoryItem(Long inventoryId, String sellerUsername) {
        Seller seller = getSellerByUsername(sellerUsername);
        SellerInventory inventory = inventoryRepository.findById(inventoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory item not found with ID: " + inventoryId));

        if (!inventory.getSeller().getId().equals(seller.getId())) {
            throw new ForbiddenException("Access denied: You do not own this inventory item");
        }

        inventoryRepository.delete(inventory);
        log.info("Inventory #{} deleted by seller #{}", inventoryId, seller.getId());
    }

    private Seller getSellerByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .or(() -> userRepository.findByEmail(username))
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        return sellerRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ForbiddenException("User does not have an active seller profile"));
    }
}
