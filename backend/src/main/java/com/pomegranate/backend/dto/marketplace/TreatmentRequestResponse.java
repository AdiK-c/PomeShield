package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.FulfillmentMode;
import com.pomegranate.backend.entity.marketplace.TreatmentRequest;
import com.pomegranate.backend.entity.marketplace.TreatmentRequestStatus;
import com.pomegranate.backend.entity.marketplace.UrgencyLevel;
import java.time.Instant;
import java.util.List;

public class TreatmentRequestResponse {

    private Long id;
    private Long farmerUserId;
    private String farmerName;
    private Long originatingScanId;
    private Long requiredCategoryId;
    private String requiredCategoryName;
    private String targetDiseaseKey;
    private String cropStage;
    private Double orchardAreaAcres;
    private String problemDescription;
    private String quantityNeeded;
    private FulfillmentMode preferredFulfillmentMode;
    private String deliveryStateCode;
    private String deliveryDistrict;
    private String deliveryTaluka;
    private String deliveryPincode;
    private UrgencyLevel urgencyLevel;
    private TreatmentRequestStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    private FarmerConsentResponse activeConsent;
    private int matchedSellersCount;
    private List<SellerMatchResponse> matches;

    public TreatmentRequestResponse() {}

    public static TreatmentRequestResponse fromEntity(TreatmentRequest request) {
        if (request == null) return null;
        TreatmentRequestResponse dto = new TreatmentRequestResponse();
        dto.setId(request.getId());
        dto.setFarmerUserId(request.getFarmerUser().getId());
        dto.setFarmerName(request.getFarmerUser().getFullName());
        dto.setOriginatingScanId(request.getOriginatingScan() != null ? request.getOriginatingScan().getId() : null);
        dto.setRequiredCategoryId(request.getRequiredCategory().getId());
        dto.setRequiredCategoryName(request.getRequiredCategory().getName());
        dto.setTargetDiseaseKey(request.getTargetDiseaseKey());
        dto.setCropStage(request.getCropStage());
        dto.setOrchardAreaAcres(request.getOrchardAreaAcres());
        dto.setProblemDescription(request.getProblemDescription());
        dto.setQuantityNeeded(request.getQuantityNeeded());
        dto.setPreferredFulfillmentMode(request.getPreferredFulfillmentMode());
        dto.setDeliveryStateCode(request.getDeliveryStateCode());
        dto.setDeliveryDistrict(request.getDeliveryDistrict());
        dto.setDeliveryTaluka(request.getDeliveryTaluka());
        dto.setDeliveryPincode(request.getDeliveryPincode());
        dto.setUrgencyLevel(request.getUrgencyLevel());
        dto.setStatus(request.getStatus());
        dto.setCreatedAt(request.getCreatedAt());
        dto.setUpdatedAt(request.getUpdatedAt());

        if (request.getConsents() != null) {
            request.getConsents().stream()
                    .filter(c -> c.isCurrentlyActive())
                    .findFirst()
                    .ifPresent(c -> dto.setActiveConsent(FarmerConsentResponse.fromEntity(c)));
        }

        if (request.getMatches() != null) {
            dto.setMatchedSellersCount(request.getMatches().size());
            dto.setMatches(request.getMatches().stream()
                    .map(SellerMatchResponse::fromEntity)
                    .toList());
        }

        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getFarmerUserId() {
        return farmerUserId;
    }

    public void setFarmerUserId(Long farmerUserId) {
        this.farmerUserId = farmerUserId;
    }

    public String getFarmerName() {
        return farmerName;
    }

    public void setFarmerName(String farmerName) {
        this.farmerName = farmerName;
    }

    public Long getOriginatingScanId() {
        return originatingScanId;
    }

    public void setOriginatingScanId(Long originatingScanId) {
        this.originatingScanId = originatingScanId;
    }

    public Long getRequiredCategoryId() {
        return requiredCategoryId;
    }

    public void setRequiredCategoryId(Long requiredCategoryId) {
        this.requiredCategoryId = requiredCategoryId;
    }

    public String getRequiredCategoryName() {
        return requiredCategoryName;
    }

    public void setRequiredCategoryName(String requiredCategoryName) {
        this.requiredCategoryName = requiredCategoryName;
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

    public FarmerConsentResponse getActiveConsent() {
        return activeConsent;
    }

    public void setActiveConsent(FarmerConsentResponse activeConsent) {
        this.activeConsent = activeConsent;
    }

    public int getMatchedSellersCount() {
        return matchedSellersCount;
    }

    public void setMatchedSellersCount(int matchedSellersCount) {
        this.matchedSellersCount = matchedSellersCount;
    }

    public List<SellerMatchResponse> getMatches() {
        return matches;
    }

    public void setMatches(List<SellerMatchResponse> matches) {
        this.matches = matches;
    }
}
