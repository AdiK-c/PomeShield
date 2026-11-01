package com.pomegranate.backend.dto.marketplace;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;

public class FarmerConsentGrantRequest {

    private List<Long> selectedSellerIds;

    @Size(max = 255, message = "Purpose cannot exceed 255 characters")
    private String purpose = "Seller Treatment Quotation and Sourcing";

    private Boolean shareProblemDescription = true;

    private Boolean shareLocation = true;

    private Boolean sharePhoneNumber = false;

    private Boolean shareExactAddress = false;

    private Boolean shareDiagnosisSummary = false;

    private Boolean shareCropImages = false;

    @Min(value = 1, message = "Validity days must be at least 1")
    @Max(value = 60, message = "Validity days cannot exceed 60")
    private Integer validityDays = 14;

    public FarmerConsentGrantRequest() {}

    public List<Long> getSelectedSellerIds() {
        return selectedSellerIds;
    }

    public void setSelectedSellerIds(List<Long> selectedSellerIds) {
        this.selectedSellerIds = selectedSellerIds;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public Boolean getShareProblemDescription() {
        return shareProblemDescription;
    }

    public void setShareProblemDescription(Boolean shareProblemDescription) {
        this.shareProblemDescription = shareProblemDescription;
    }

    public Boolean getShareLocation() {
        return shareLocation;
    }

    public void setShareLocation(Boolean shareLocation) {
        this.shareLocation = shareLocation;
    }

    public Boolean getSharePhoneNumber() {
        return sharePhoneNumber;
    }

    public void setSharePhoneNumber(Boolean sharePhoneNumber) {
        this.sharePhoneNumber = sharePhoneNumber;
    }

    public Boolean getShareExactAddress() {
        return shareExactAddress;
    }

    public void setShareExactAddress(Boolean shareExactAddress) {
        this.shareExactAddress = shareExactAddress;
    }

    public Boolean getShareDiagnosisSummary() {
        return shareDiagnosisSummary;
    }

    public void setShareDiagnosisSummary(Boolean shareDiagnosisSummary) {
        this.shareDiagnosisSummary = shareDiagnosisSummary;
    }

    public Boolean getShareCropImages() {
        return shareCropImages;
    }

    public void setShareCropImages(Boolean shareCropImages) {
        this.shareCropImages = shareCropImages;
    }

    public Integer getValidityDays() {
        return validityDays;
    }

    public void setValidityDays(Integer validityDays) {
        this.validityDays = validityDays;
    }
}
