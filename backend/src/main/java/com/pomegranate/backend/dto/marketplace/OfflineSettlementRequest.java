package com.pomegranate.backend.dto.marketplace;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class OfflineSettlementRequest {

    @NotNull(message = "orderId is required")
    private Long orderId;

    @Min(value = 1, message = "amountInPaise must be greater than zero")
    private long amountInPaise;

    private String settlementType = "CASH_ON_DELIVERY"; // UPI_DIRECT, BANK_TRANSFER_NEFT_RTGS, CASH_ON_DELIVERY

    private String referenceNote;

    public OfflineSettlementRequest() {}

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public long getAmountInPaise() { return amountInPaise; }
    public void setAmountInPaise(long amountInPaise) { this.amountInPaise = amountInPaise; }

    public String getSettlementType() { return settlementType; }
    public void setSettlementType(String settlementType) { this.settlementType = settlementType; }

    public String getReferenceNote() { return referenceNote; }
    public void setReferenceNote(String referenceNote) { this.referenceNote = referenceNote; }
}
