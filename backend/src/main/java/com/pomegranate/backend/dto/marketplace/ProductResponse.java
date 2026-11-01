package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.Product;
import com.pomegranate.backend.entity.marketplace.ToxicityBand;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ProductResponse {

    private Long id;
    private Long categoryId;
    private String categoryName;
    private String categoryCode;
    private Long sellerId;
    private String sellerBusinessName;
    private String brandName;
    private String genericChemicalName;
    private String manufacturer;
    private String regulatoryRegistrationNumber;
    private String targetCrop;
    private ToxicityBand toxicityClassification;
    private boolean requiresPrescription;
    private String standardPackSize;
    private String description;
    private String imageUrl;
    private boolean featured;
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;
    private List<ProductLabelInstructionDto> labelInstructions = new ArrayList<>();

    public ProductResponse() {}

    public static ProductResponse fromEntity(Product p) {
        ProductResponse r = new ProductResponse();
        r.setId(p.getId());
        if (p.getCategory() != null) {
            r.setCategoryId(p.getCategory().getId());
            r.setCategoryName(p.getCategory().getName());
            r.setCategoryCode(p.getCategory().getCode());
        }
        if (p.getSeller() != null) {
            r.setSellerId(p.getSeller().getId());
            r.setSellerBusinessName(p.getSeller().getBusinessName());
        }
        r.setBrandName(p.getBrandName());
        r.setGenericChemicalName(p.getGenericChemicalName());
        r.setManufacturer(p.getManufacturer());
        r.setRegulatoryRegistrationNumber(p.getRegulatoryRegistrationNumber());
        r.setTargetCrop(p.getTargetCrop());
        r.setToxicityClassification(p.getToxicityClassification());
        r.setRequiresPrescription(p.isRequiresPrescription());
        r.setStandardPackSize(p.getStandardPackSize());
        r.setDescription(p.getDescription());
        r.setImageUrl(p.getImageUrl());
        r.setFeatured(p.isFeatured());
        r.setActive(p.isActive());
        r.setCreatedAt(p.getCreatedAt());
        r.setUpdatedAt(p.getUpdatedAt());
        if (p.getLabelInstructions() != null) {
            r.setLabelInstructions(p.getLabelInstructions().stream()
                    .map(ProductLabelInstructionDto::fromEntity)
                    .collect(Collectors.toList()));
        }
        return r;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public void setCategoryCode(String categoryCode) {
        this.categoryCode = categoryCode;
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

    public String getBrandName() {
        return brandName;
    }

    public void setBrandName(String brandName) {
        this.brandName = brandName;
    }

    public String getGenericChemicalName() {
        return genericChemicalName;
    }

    public void setGenericChemicalName(String genericChemicalName) {
        this.genericChemicalName = genericChemicalName;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public void setManufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
    }

    public String getRegulatoryRegistrationNumber() {
        return regulatoryRegistrationNumber;
    }

    public void setRegulatoryRegistrationNumber(String regulatoryRegistrationNumber) {
        this.regulatoryRegistrationNumber = regulatoryRegistrationNumber;
    }

    public String getTargetCrop() {
        return targetCrop;
    }

    public void setTargetCrop(String targetCrop) {
        this.targetCrop = targetCrop;
    }

    public ToxicityBand getToxicityClassification() {
        return toxicityClassification;
    }

    public void setToxicityClassification(ToxicityBand toxicityClassification) {
        this.toxicityClassification = toxicityClassification;
    }

    public boolean isRequiresPrescription() {
        return requiresPrescription;
    }

    public void setRequiresPrescription(boolean requiresPrescription) {
        this.requiresPrescription = requiresPrescription;
    }

    public String getStandardPackSize() {
        return standardPackSize;
    }

    public void setStandardPackSize(String standardPackSize) {
        this.standardPackSize = standardPackSize;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public boolean isFeatured() {
        return featured;
    }

    public void setFeatured(boolean featured) {
        this.featured = featured;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<ProductLabelInstructionDto> getLabelInstructions() {
        return labelInstructions;
    }

    public void setLabelInstructions(List<ProductLabelInstructionDto> labelInstructions) {
        this.labelInstructions = labelInstructions;
    }
}
