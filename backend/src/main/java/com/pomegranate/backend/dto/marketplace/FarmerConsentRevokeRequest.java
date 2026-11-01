package com.pomegranate.backend.dto.marketplace;

import jakarta.validation.constraints.Size;

public class FarmerConsentRevokeRequest {

    @Size(max = 500, message = "Reason cannot exceed 500 characters")
    private String reason;

    public FarmerConsentRevokeRequest() {}

    public FarmerConsentRevokeRequest(String reason) {
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
