package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.ToxicityBand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class ProductCreateRequest {

    @NotNull(message = "Category ID is required")
    private Long categoryId;

    @NotBlank(message = "Brand name is required")
    @Size(max = 150, message = "Brand name cannot exceed 150 characters")
    private String brandName;

    @NotBlank(message = "Generic chemical name is required")
    @Size(max = 200, message = "Generic chemical name cannot exceed 200 characters")
    private String genericChemicalName;

    @NotBlank(message = "Manufacturer is required")
    @Size(max = 150, message = "Manufacturer cannot exceed 150 characters")
    private String manufacturer;

    @Size(max = 100, message = "Regulatory registration number cannot exceed 100 characters")
    private String regulatoryRegistrationNumber;

    @NotBlank(message = "Target crop is required")
    @Size(max = 100, message = "Target crop cannot exceed 100 characters")
    private String targetCrop = "Pomegranate";

    private ToxicityBand toxicityClassification = ToxicityBand.NOT_APPLICABLE;

    private boolean requiresPrescription = false;

    @NotBlank(message = "Standard pack size is required")
    @Size(max = 50, message = "Standard pack size cannot exceed 50 characters")
    private String standardPackSize;

    private String description;
    private String imageUrl;
    private boolean isFeatured = false;

    @Valid
    private List<ProductLabelInstructionDto> labelInstructions = new ArrayList<>();

    public ProductCreateRequest() {}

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

    public boolean isFeatured() {
        return isFeatured;
    }

    public void setFeatured(boolean isFeatured) {
        this.isFeatured = isFeatured;
    }
}
