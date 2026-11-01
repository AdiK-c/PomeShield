package com.pomegranate.backend.dto.marketplace;

import jakarta.validation.constraints.NotNull;

public class UpdateSellerStatusRequest {

    @NotNull(message = "Active flag is required")
    private Boolean active;

    private String reason;

    public UpdateSellerStatusRequest() {}

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
