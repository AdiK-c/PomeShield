package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.ConsentStatus;
import com.pomegranate.backend.entity.marketplace.FarmerConsent;
import java.time.Instant;

public class FarmerConsentResponse {

    private Long id;
    private Long treatmentRequestId;
    private String purpose;
    private boolean shareProblemDescription;
    private boolean shareLocation;
    private boolean sharePhoneNumber;
    private boolean shareExactAddress;
    private boolean shareDiagnosisSummary;
    private boolean shareCropImages;
    private ConsentStatus status;
    private Instant grantedAt;
    private Instant expiresAt;
    private Instant revokedAt;
    private String revocationReason;

    public FarmerConsentResponse() {}

    public static FarmerConsentResponse fromEntity(FarmerConsent consent) {
        if (consent == null) return null;
        FarmerConsentResponse dto = new FarmerConsentResponse();
        dto.setId(consent.getId());
        dto.setTreatmentRequestId(consent.getTreatmentRequest().getId());
        dto.setPurpose(consent.getPurpose());
        dto.setShareProblemDescription(consent.isShareProblemDescription());
        dto.setShareLocation(consent.isShareLocation());
        dto.setSharePhoneNumber(consent.isSharePhoneNumber());
        dto.setShareExactAddress(consent.isShareExactAddress());
        dto.setShareDiagnosisSummary(consent.isShareDiagnosisSummary());
        dto.setShareCropImages(consent.isShareCropImages());
        dto.setStatus(consent.getStatus());
        dto.setGrantedAt(consent.getGrantedAt());
        dto.setExpiresAt(consent.getExpiresAt());
        dto.setRevokedAt(consent.getRevokedAt());
        dto.setRevocationReason(consent.getRevocationReason());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTreatmentRequestId() {
        return treatmentRequestId;
    }

    public void setTreatmentRequestId(Long treatmentRequestId) {
        this.treatmentRequestId = treatmentRequestId;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public boolean isShareProblemDescription() {
        return shareProblemDescription;
    }

    public void setShareProblemDescription(boolean shareProblemDescription) {
        this.shareProblemDescription = shareProblemDescription;
    }

    public boolean isShareLocation() {
        return shareLocation;
    }

    public void setShareLocation(boolean shareLocation) {
        this.shareLocation = shareLocation;
    }

    public boolean isSharePhoneNumber() {
        return sharePhoneNumber;
    }

    public void setSharePhoneNumber(boolean sharePhoneNumber) {
        this.sharePhoneNumber = sharePhoneNumber;
    }

    public boolean isShareExactAddress() {
        return shareExactAddress;
    }

    public void setShareExactAddress(boolean shareExactAddress) {
        this.shareExactAddress = shareExactAddress;
    }

    public boolean isShareDiagnosisSummary() {
        return shareDiagnosisSummary;
    }

    public void setShareDiagnosisSummary(boolean shareDiagnosisSummary) {
        this.shareDiagnosisSummary = shareDiagnosisSummary;
    }

    public boolean isShareCropImages() {
        return shareCropImages;
    }

    public void setShareCropImages(boolean shareCropImages) {
        this.shareCropImages = shareCropImages;
    }

    public ConsentStatus getStatus() {
        return status;
    }

    public void setStatus(ConsentStatus status) {
        this.status = status;
    }

    public Instant getGrantedAt() {
        return grantedAt;
    }

    public void setGrantedAt(Instant grantedAt) {
        this.grantedAt = grantedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public void setRevokedAt(Instant revokedAt) {
        this.revokedAt = revokedAt;
    }

    public String getRevocationReason() {
        return revocationReason;
    }

    public void setRevocationReason(String revocationReason) {
        this.revocationReason = revocationReason;
    }
}
