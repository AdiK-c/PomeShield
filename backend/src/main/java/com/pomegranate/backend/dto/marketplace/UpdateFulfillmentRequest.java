package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.OrderFulfillmentStatus;
import jakarta.validation.constraints.NotNull;

public class UpdateFulfillmentRequest {

    @NotNull(message = "Fulfillment status is required")
    private OrderFulfillmentStatus status;

    private String trackingNumber;
    private String notes;

    public UpdateFulfillmentRequest() {}

    public UpdateFulfillmentRequest(OrderFulfillmentStatus status, String trackingNumber, String notes) {
        this.status = status;
        this.trackingNumber = trackingNumber;
        this.notes = notes;
    }

    public OrderFulfillmentStatus getStatus() { return status; }
    public void setStatus(OrderFulfillmentStatus status) { this.status = status; }

    public String getTrackingNumber() { return trackingNumber; }
    public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
