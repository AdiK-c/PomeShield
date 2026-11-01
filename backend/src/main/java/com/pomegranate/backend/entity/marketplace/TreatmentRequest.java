package com.pomegranate.backend.entity.marketplace;

import com.pomegranate.backend.entity.Scan;
import com.pomegranate.backend.entity.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "treatment_requests")
public class TreatmentRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_user_id", nullable = false)
    private User farmerUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "originating_scan_id")
    private Scan originatingScan;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "required_category_id", nullable = false)
    private ProductCategory requiredCategory;

    @Column(name = "target_disease_key", length = 100)
    private String targetDiseaseKey;

    @Column(name = "crop_stage", length = 50)
    private String cropStage;

    @Column(name = "orchard_area_acres")
    private Double orchardAreaAcres;

    @Column(name = "problem_description", nullable = false, columnDefinition = "TEXT")
    private String problemDescription;

    @Column(name = "quantity_needed", length = 100)
    private String quantityNeeded;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_fulfillment_mode", nullable = false, length = 30)
    private FulfillmentMode preferredFulfillmentMode = FulfillmentMode.ANY;

    @Column(name = "delivery_state_code", length = 10)
    private String deliveryStateCode;

    @Column(name = "delivery_district", nullable = false, length = 100)
    private String deliveryDistrict;

    @Column(name = "delivery_taluka", nullable = false, length = 100)
    private String deliveryTaluka;

    @Column(name = "delivery_pincode", nullable = false, length = 10)
    private String deliveryPincode;

    @Enumerated(EnumType.STRING)
    @Column(name = "urgency_level", nullable = false, length = 20)
    private UrgencyLevel urgencyLevel = UrgencyLevel.NORMAL;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private TreatmentRequestStatus status = TreatmentRequestStatus.MATCHING;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "treatmentRequest", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<FarmerConsent> consents = new ArrayList<>();

    @OneToMany(mappedBy = "treatmentRequest", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<TreatmentRequestSellerMatch> matches = new ArrayList<>();

    public TreatmentRequest() {}

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (updatedAt == null) {
            updatedAt = Instant.now();
        }
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getFarmerUser() {
        return farmerUser;
    }

    public void setFarmerUser(User farmerUser) {
        this.farmerUser = farmerUser;
    }

    public Scan getOriginatingScan() {
        return originatingScan;
    }

    public void setOriginatingScan(Scan originatingScan) {
        this.originatingScan = originatingScan;
    }

    public ProductCategory getRequiredCategory() {
        return requiredCategory;
    }

    public void setRequiredCategory(ProductCategory requiredCategory) {
        this.requiredCategory = requiredCategory;
    }

    public String getTargetDiseaseKey() {
        return targetDiseaseKey;
    }

    public void setTargetDiseaseKey(String targetDiseaseKey) {
        this.targetDiseaseKey = targetDiseaseKey;
    }

    public String getCropStage() {
        return cropStage;
    }

    public void setCropStage(String cropStage) {
        this.cropStage = cropStage;
    }

    public Double getOrchardAreaAcres() {
        return orchardAreaAcres;
    }

    public void setOrchardAreaAcres(Double orchardAreaAcres) {
        this.orchardAreaAcres = orchardAreaAcres;
    }

    public String getProblemDescription() {
        return problemDescription;
    }

    public void setProblemDescription(String problemDescription) {
        this.problemDescription = problemDescription;
    }

    public String getQuantityNeeded() {
        return quantityNeeded;
    }

    public void setQuantityNeeded(String quantityNeeded) {
        this.quantityNeeded = quantityNeeded;
    }

    public FulfillmentMode getPreferredFulfillmentMode() {
        return preferredFulfillmentMode;
    }

    public void setPreferredFulfillmentMode(FulfillmentMode preferredFulfillmentMode) {
        this.preferredFulfillmentMode = preferredFulfillmentMode;
    }

    public String getDeliveryStateCode() {
        return deliveryStateCode;
    }

    public void setDeliveryStateCode(String deliveryStateCode) {
        this.deliveryStateCode = deliveryStateCode;
    }

    public String getDeliveryDistrict() {
        return deliveryDistrict;
    }

    public void setDeliveryDistrict(String deliveryDistrict) {
        this.deliveryDistrict = deliveryDistrict;
    }

    public String getDeliveryTaluka() {
        return deliveryTaluka;
    }

    public void setDeliveryTaluka(String deliveryTaluka) {
        this.deliveryTaluka = deliveryTaluka;
    }

    public String getDeliveryPincode() {
        return deliveryPincode;
    }

    public void setDeliveryPincode(String deliveryPincode) {
        this.deliveryPincode = deliveryPincode;
    }

    public UrgencyLevel getUrgencyLevel() {
        return urgencyLevel;
    }

    public void setUrgencyLevel(UrgencyLevel urgencyLevel) {
        this.urgencyLevel = urgencyLevel;
    }

    public TreatmentRequestStatus getStatus() {
        return status;
    }

    public void setStatus(TreatmentRequestStatus status) {
        this.status = status;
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

    public List<FarmerConsent> getConsents() {
        return consents;
    }

    public void setConsents(List<FarmerConsent> consents) {
        this.consents = consents;
    }

    public List<TreatmentRequestSellerMatch> getMatches() {
        return matches;
    }

    public void setMatches(List<TreatmentRequestSellerMatch> matches) {
        this.matches = matches;
    }
}
