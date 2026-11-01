package com.pomegranate.backend.entity.marketplace;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private ProductCategory category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id")
    private Seller seller;

    @Column(name = "brand_name", nullable = false, length = 150)
    private String brandName;

    @Column(name = "generic_chemical_name", nullable = false, length = 200)
    private String genericChemicalName;

    @Column(name = "manufacturer", nullable = false, length = 150)
    private String manufacturer;

    @Column(name = "regulatory_registration_number", length = 100)
    private String regulatoryRegistrationNumber;

    @Column(name = "target_crop", nullable = false, length = 100)
    private String targetCrop = "Pomegranate";

    @Enumerated(EnumType.STRING)
    @Column(name = "toxicity_classification", length = 50)
    private ToxicityBand toxicityClassification;

    @Column(name = "requires_prescription", nullable = false)
    private boolean requiresPrescription = false;

    @Column(name = "standard_pack_size", nullable = false, length = 50)
    private String standardPackSize;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "is_featured", nullable = false)
    private boolean featured = false;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductLabelInstruction> labelInstructions = new ArrayList<>();

    public Product() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ProductCategory getCategory() {
        return category;
    }

    public void setCategory(ProductCategory category) {
        this.category = category;
    }

    public Seller getSeller() {
        return seller;
    }

    public void setSeller(Seller seller) {
        this.seller = seller;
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

    public List<ProductLabelInstruction> getLabelInstructions() {
        return labelInstructions;
    }

    public void setLabelInstructions(List<ProductLabelInstruction> labelInstructions) {
        this.labelInstructions = labelInstructions;
    }

    public void addLabelInstruction(ProductLabelInstruction instruction) {
        labelInstructions.add(instruction);
        instruction.setProduct(this);
    }
}
