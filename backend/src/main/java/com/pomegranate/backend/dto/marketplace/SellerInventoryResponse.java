package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.SellerInventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public class SellerInventoryResponse {

    private Long id;
    private Long sellerId;
    private String sellerBusinessName;
    private Long productId;
    private String productBrandName;
    private String productGenericChemicalName;
    private String categoryCode;
    private String categoryName;
    private int stockQuantity;
    private String unitOfMeasure;
    private BigDecimal mrpInr;
    private BigDecimal sellingPriceInr;
    private String batchNumber;
    private LocalDate manufacturingDate;
    private LocalDate expiryDate;
    private boolean available;
    private Instant lastStockUpdatedAt;
    private Long version;

    public SellerInventoryResponse() {}

    public static SellerInventoryResponse fromEntity(SellerInventory entity) {
        SellerInventoryResponse r = new SellerInventoryResponse();
        r.setId(entity.getId());
        if (entity.getSeller() != null) {
            r.setSellerId(entity.getSeller().getId());
            r.setSellerBusinessName(entity.getSeller().getBusinessName());
        }
        if (entity.getProduct() != null) {
            r.setProductId(entity.getProduct().getId());
            r.setProductBrandName(entity.getProduct().getBrandName());
            r.setProductGenericChemicalName(entity.getProduct().getGenericChemicalName());
            if (entity.getProduct().getCategory() != null) {
                r.setCategoryCode(entity.getProduct().getCategory().getCode());
                r.setCategoryName(entity.getProduct().getCategory().getName());
            }
        }
        r.setStockQuantity(entity.getStockQuantity());
        r.setUnitOfMeasure(entity.getUnitOfMeasure());
        r.setMrpInr(entity.getMrpInr());
        r.setSellingPriceInr(entity.getSellingPriceInr());
        r.setBatchNumber(entity.getBatchNumber());
        r.setManufacturingDate(entity.getManufacturingDate());
        r.setExpiryDate(entity.getExpiryDate());
        r.setAvailable(entity.isAvailable());
        r.setLastStockUpdatedAt(entity.getLastStockUpdatedAt());
        r.setVersion(entity.getVersion());
        return r;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public void setSellerId(Long sellerId) {
        this.sellerId = sellerId;
    }

    public String getSellerBusinessName() {
        return sellerBusinessName;
    }

    public void setSellerBusinessName(String sellerBusinessName) {
        this.sellerBusinessName = sellerBusinessName;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getProductBrandName() {
        return productBrandName;
    }

    public void setProductBrandName(String productBrandName) {
        this.productBrandName = productBrandName;
    }

    public String getProductGenericChemicalName() {
        return productGenericChemicalName;
    }

    public void setProductGenericChemicalName(String productGenericChemicalName) {
        this.productGenericChemicalName = productGenericChemicalName;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public void setCategoryCode(String categoryCode) {
        this.categoryCode = categoryCode;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public int getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(int stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public String getUnitOfMeasure() {
        return unitOfMeasure;
    }

    public void setUnitOfMeasure(String unitOfMeasure) {
        this.unitOfMeasure = unitOfMeasure;
    }

    public BigDecimal getMrpInr() {
        return mrpInr;
    }

    public void setMrpInr(BigDecimal mrpInr) {
        this.mrpInr = mrpInr;
    }

    public BigDecimal getSellingPriceInr() {
        return sellingPriceInr;
    }

    public void setSellingPriceInr(BigDecimal sellingPriceInr) {
        this.sellingPriceInr = sellingPriceInr;
    }

    public String getBatchNumber() {
        return batchNumber;
    }

    public void setBatchNumber(String batchNumber) {
        this.batchNumber = batchNumber;
    }

    public LocalDate getManufacturingDate() {
        return manufacturingDate;
    }

    public void setManufacturingDate(LocalDate manufacturingDate) {
        this.manufacturingDate = manufacturingDate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public Instant getLastStockUpdatedAt() {
        return lastStockUpdatedAt;
    }

    public void setLastStockUpdatedAt(Instant lastStockUpdatedAt) {
        this.lastStockUpdatedAt = lastStockUpdatedAt;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
