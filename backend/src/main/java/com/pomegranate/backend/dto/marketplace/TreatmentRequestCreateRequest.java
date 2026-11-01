package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.FulfillmentMode;
import com.pomegranate.backend.entity.marketplace.UrgencyLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class TreatmentRequestCreateRequest {

    @NotNull(message = "Required category ID is mandatory")
    private Long requiredCategoryId;

    private Long originatingScanId;

    @Size(max = 100, message = "Target disease key cannot exceed 100 characters")
    private String targetDiseaseKey;

    @Size(max = 50, message = "Crop stage cannot exceed 50 characters")
    private String cropStage;

    private Double orchardAreaAcres;

    @NotBlank(message = "Problem description is mandatory")
    private String problemDescription;

    @Size(max = 100, message = "Quantity needed cannot exceed 100 characters")
    private String quantityNeeded;

    private FulfillmentMode preferredFulfillmentMode = FulfillmentMode.ANY;

    @Size(max = 10, message = "Delivery state code cannot exceed 10 characters")
    private String deliveryStateCode;

    @NotBlank(message = "Delivery district is mandatory")
    @Size(max = 100, message = "Delivery district cannot exceed 100 characters")
    private String deliveryDistrict;

    @NotBlank(message = "Delivery taluka is mandatory")
    @Size(max = 100, message = "Delivery taluka cannot exceed 100 characters")
    private String deliveryTaluka;

    @NotBlank(message = "Delivery pincode is mandatory")
    @Size(max = 10, message = "Delivery pincode cannot exceed 10 characters")
    private String deliveryPincode;

    private UrgencyLevel urgencyLevel = UrgencyLevel.NORMAL;

    public TreatmentRequestCreateRequest() {}

    public Long getRequiredCategoryId() {
        return requiredCategoryId;
    }

    public void setRequiredCategoryId(Long requiredCategoryId) {
        this.requiredCategoryId = requiredCategoryId;
    }

    public Long getOriginatingScanId() {
        return originatingScanId;
    }

    public void setOriginatingScanId(Long originatingScanId) {
        this.originatingScanId = originatingScanId;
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
}
