package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.FulfillmentMode;
import com.pomegranate.backend.entity.marketplace.SellerMatchStatus;
import com.pomegranate.backend.entity.marketplace.TreatmentRequest;
import com.pomegranate.backend.entity.marketplace.TreatmentRequestSellerMatch;
import com.pomegranate.backend.entity.marketplace.UrgencyLevel;
import java.time.Instant;

public class SellerTreatmentRequestSummaryResponse {

    private Long matchId;
    private Long treatmentRequestId;
    private String requiredCategoryName;
    private String cropStage;
    private FulfillmentMode preferredFulfillmentMode;
    private String deliveryDistrict;
    private String deliveryTaluka;
    private UrgencyLevel urgencyLevel;
    private Instant matchedAt;
    private SellerMatchStatus matchStatus;

    public SellerTreatmentRequestSummaryResponse() {}

    public static SellerTreatmentRequestSummaryResponse fromMatch(TreatmentRequestSellerMatch match) {
        if (match == null) return null;
        TreatmentRequest tr = match.getTreatmentRequest();
        SellerTreatmentRequestSummaryResponse dto = new SellerTreatmentRequestSummaryResponse();
        dto.setMatchId(match.getId());
        dto.setTreatmentRequestId(tr.getId());
        dto.setRequiredCategoryName(match.getMatchedCategory().getName());
        dto.setCropStage(tr.getCropStage());
        dto.setPreferredFulfillmentMode(tr.getPreferredFulfillmentMode());
        dto.setDeliveryDistrict(tr.getDeliveryDistrict());
        dto.setDeliveryTaluka(tr.getDeliveryTaluka());
        dto.setUrgencyLevel(tr.getUrgencyLevel());
        dto.setMatchedAt(match.getMatchedAt());
        dto.setMatchStatus(match.getMatchStatus());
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

    public FulfillmentMode getPreferredFulfillmentMode() {
        return preferredFulfillmentMode;
    }

    public void setPreferredFulfillmentMode(FulfillmentMode preferredFulfillmentMode) {
        this.preferredFulfillmentMode = preferredFulfillmentMode;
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

    public UrgencyLevel getUrgencyLevel() {
        return urgencyLevel;
    }

    public void setUrgencyLevel(UrgencyLevel urgencyLevel) {
        this.urgencyLevel = urgencyLevel;
    }

    public Instant getMatchedAt() {
        return matchedAt;
    }

    public void setMatchedAt(Instant matchedAt) {
        this.matchedAt = matchedAt;
    }

    public SellerMatchStatus getMatchStatus() {
        return matchStatus;
    }

    public void setMatchStatus(SellerMatchStatus matchStatus) {
        this.matchStatus = matchStatus;
    }
}
