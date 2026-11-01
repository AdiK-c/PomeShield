package com.pomegranate.backend.dto.marketplace;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class DisputeCreateRequest {

    @NotNull(message = "receiptId is required")
    private Long receiptId;

    @NotBlank(message = "disputeReason is required")
    private String disputeReason;

    public DisputeCreateRequest() {}

    public Long getReceiptId() { return receiptId; }
    public void setReceiptId(Long receiptId) { this.receiptId = receiptId; }

    public String getDisputeReason() { return disputeReason; }
    public void setDisputeReason(String disputeReason) { this.disputeReason = disputeReason; }
}
