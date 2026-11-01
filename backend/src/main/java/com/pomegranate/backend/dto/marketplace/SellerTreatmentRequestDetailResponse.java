package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.Prediction;
import com.pomegranate.backend.entity.Scan;
import com.pomegranate.backend.entity.marketplace.FarmerConsent;
import com.pomegranate.backend.entity.marketplace.FulfillmentMode;
import com.pomegranate.backend.entity.marketplace.SellerMatchStatus;
import com.pomegranate.backend.entity.marketplace.TreatmentRequest;
import com.pomegranate.backend.entity.marketplace.TreatmentRequestSellerMatch;
import com.pomegranate.backend.entity.marketplace.UrgencyLevel;
import java.time.Instant;

public class SellerTreatmentRequestDetailResponse {

    private Long matchId;
    private Long treatmentRequestId;
    private String requiredCategoryName;
    private String cropStage;
    private Double orchardAreaAcres;
    private String problemDescription;
    private String quantityNeeded;
    private FulfillmentMode preferredFulfillmentMode;
    private UrgencyLevel urgencyLevel;
    private SellerMatchStatus matchStatus;

    // Consent-filtered location
    private String deliveryStateCode;
    private String deliveryDistrict;
    private String deliveryTaluka;
    private String deliveryPincode;

    // Consent-filtered contact
    private String farmerPhoneNumber;
    private String farmerExactAddress;

    // Consent-filtered diagnosis summary
    private String diagnosisDisease;
    private Double diagnosisConfidence;
    private String diagnosisOrganType;
    private Boolean hasCropImage;

    // Consent validity metadata
    private String consentPurpose;
    private Instant consentGrantedAt;
    private Instant consentExpiresAt;

    public SellerTreatmentRequestDetailResponse() {}

    public static SellerTreatmentRequestDetailResponse fromMatchAndConsent(TreatmentRequestSellerMatch match, FarmerConsent consent) {
        if (match == null) return null;
        TreatmentRequest tr = match.getTreatmentRequest();
        SellerTreatmentRequestDetailResponse dto = new SellerTreatmentRequestDetailResponse();

        dto.setMatchId(match.getId());
        dto.setTreatmentRequestId(tr.getId());
        dto.setRequiredCategoryName(match.getMatchedCategory().getName());
        dto.setCropStage(tr.getCropStage());
        dto.setOrchardAreaAcres(tr.getOrchardAreaAcres());
        dto.setQuantityNeeded(tr.getQuantityNeeded());
        dto.setPreferredFulfillmentMode(tr.getPreferredFulfillmentMode());
        dto.setUrgencyLevel(tr.getUrgencyLevel());
        dto.setMatchStatus(match.getMatchStatus());

        if (consent != null && consent.isCurrentlyActive()) {
            dto.setConsentPurpose(consent.getPurpose());
            dto.setConsentGrantedAt(consent.getGrantedAt());
            dto.setConsentExpiresAt(consent.getExpiresAt());

            // Problem description
            if (consent.isShareProblemDescription()) {
                dto.setProblemDescription(tr.getProblemDescription());
            } else {
                dto.setProblemDescription("[Redacted by farmer consent]");
            }

            // Location
            if (consent.isShareLocation()) {
                dto.setDeliveryStateCode(tr.getDeliveryStateCode());
                dto.setDeliveryDistrict(tr.getDeliveryDistrict());
                dto.setDeliveryTaluka(tr.getDeliveryTaluka());
                dto.setDeliveryPincode(tr.getDeliveryPincode());
            } else {
                dto.setDeliveryStateCode("[Redacted]");
                dto.setDeliveryDistrict("[Redacted]");
                dto.setDeliveryTaluka("[Redacted]");
                dto.setDeliveryPincode("[Redacted]");
            }

            // Phone
            if (consent.isSharePhoneNumber() && tr.getFarmerUser() != null) {
                dto.setFarmerPhoneNumber(tr.getFarmerUser().getPhoneNumber());
            }

            // Exact address
            if (consent.isShareExactAddress()) {
                dto.setFarmerExactAddress(tr.getDeliveryTaluka() + ", " + tr.getDeliveryDistrict() + " - " + tr.getDeliveryPincode());
            }

            // Diagnosis summary (Never full history)
            if (consent.isShareDiagnosisSummary() && tr.getOriginatingScan() != null) {
                Scan scan = tr.getOriginatingScan();
                dto.setDiagnosisOrganType(scan.getOrganType());
                Prediction pred = scan.getPrediction();
                if (pred != null) {
                    dto.setDiagnosisDisease(pred.getFinalDiagnosis());
                    dto.setDiagnosisConfidence(pred.getXgbConfidence());
                }
            }

            // Crop images: watermarked presence flag only; never expose local absolute disk path
            if (consent.isShareCropImages() && tr.getOriginatingScan() != null) {
                dto.setHasCropImage(true);
            } else {
                dto.setHasCropImage(false);
            }
        } else {
            dto.setProblemDescription("[No active consent]");
            dto.setDeliveryStateCode("[No active consent]");
            dto.setDeliveryDistrict("[No active consent]");
            dto.setDeliveryTaluka("[No active consent]");
            dto.setDeliveryPincode("[No active consent]");
            dto.setHasCropImage(false);
        }

        return dto;
    }

    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }

    public Long getTreatmentRequestId() {
        return treatmentRequestId;
    }

    public void setTreatmentRequestId(Long treatmentRequestId) {
        this.treatmentRequestId = treatmentRequestId;
    }

    public String getRequiredCategoryName() {
        return requiredCategoryName;
    }

    public void setRequiredCategoryName(String requiredCategoryName) {
        this.requiredCategoryName = requiredCategoryName;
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

    public UrgencyLevel getUrgencyLevel() {
        return urgencyLevel;
    }

    public void setUrgencyLevel(UrgencyLevel urgencyLevel) {
        this.urgencyLevel = urgencyLevel;
    }

    public SellerMatchStatus getMatchStatus() {
        return matchStatus;
    }

    public void setMatchStatus(SellerMatchStatus matchStatus) {
        this.matchStatus = matchStatus;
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

    public String getFarmerPhoneNumber() {
        return farmerPhoneNumber;
    }

    public void setFarmerPhoneNumber(String farmerPhoneNumber) {
        this.farmerPhoneNumber = farmerPhoneNumber;
    }

    public String getFarmerExactAddress() {
        return farmerExactAddress;
    }

    public void setFarmerExactAddress(String farmerExactAddress) {
        this.farmerExactAddress = farmerExactAddress;
    }

    public String getDiagnosisDisease() {
        return diagnosisDisease;
    }

    public void setDiagnosisDisease(String diagnosisDisease) {
        this.diagnosisDisease = diagnosisDisease;
    }

    public Double getDiagnosisConfidence() {
        return diagnosisConfidence;
    }

    public void setDiagnosisConfidence(Double diagnosisConfidence) {
        this.diagnosisConfidence = diagnosisConfidence;
    }

    public String getDiagnosisOrganType() {
        return diagnosisOrganType;
    }

    public void setDiagnosisOrganType(String diagnosisOrganType) {
        this.diagnosisOrganType = diagnosisOrganType;
    }

    public Boolean getHasCropImage() {
        return hasCropImage;
    }

    public void setHasCropImage(Boolean hasCropImage) {
        this.hasCropImage = hasCropImage;
    }

    public String getConsentPurpose() {
        return consentPurpose;
    }

    public void setConsentPurpose(String consentPurpose) {
        this.consentPurpose = consentPurpose;
    }

    public Instant getConsentGrantedAt() {
        return consentGrantedAt;
    }

    public void setConsentGrantedAt(Instant consentGrantedAt) {
        this.consentGrantedAt = consentGrantedAt;
    }

    public Instant getConsentExpiresAt() {
        return consentExpiresAt;
    }

    public void setConsentExpiresAt(Instant consentExpiresAt) {
        this.consentExpiresAt = consentExpiresAt;
    }
}
