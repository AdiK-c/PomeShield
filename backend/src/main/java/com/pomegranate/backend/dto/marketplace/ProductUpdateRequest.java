package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.ToxicityBand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.List;

public class ProductUpdateRequest {

    private Long categoryId;

    @Size(max = 150, message = "Brand name cannot exceed 150 characters")
    private String brandName;

    @Size(max = 200, message = "Generic chemical name cannot exceed 200 characters")
    private String genericChemicalName;

    @Size(max = 150, message = "Manufacturer cannot exceed 150 characters")
    private String manufacturer;

    @Size(max = 100, message = "Regulatory registration number cannot exceed 100 characters")
    private String regulatoryRegistrationNumber;

    @Size(max = 100, message = "Target crop cannot exceed 100 characters")
    private String targetCrop;

    private ToxicityBand toxicityClassification;

    private Boolean requiresPrescription;

    @Size(max = 50, message = "Standard pack size cannot exceed 50 characters")
    private String standardPackSize;

    private Boolean active;
    private String description;
    private String imageUrl;
    private Boolean featured;

    @Valid
    private List<ProductLabelInstructionDto> labelInstructions;

    public ProductUpdateRequest() {}

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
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

    public Boolean getRequiresPrescription() {
        return requiresPrescription;
    }

    public void setRequiresPrescription(Boolean requiresPrescription) {
        this.requiresPrescription = requiresPrescription;
    }

    public String getStandardPackSize() {
        return standardPackSize;
    }

    public void setStandardPackSize(String standardPackSize) {
        this.standardPackSize = standardPackSize;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public List<ProductLabelInstructionDto> getLabelInstructions() {
        return labelInstructions;
    }

    public void setLabelInstructions(List<ProductLabelInstructionDto> labelInstructions) {
        this.labelInstructions = labelInstructions;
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

    public Boolean getFeatured() {
        return featured;
    }

    public void setFeatured(Boolean featured) {
        this.featured = featured;
    }
}
