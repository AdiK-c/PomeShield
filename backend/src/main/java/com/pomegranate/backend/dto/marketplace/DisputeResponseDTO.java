package com.pomegranate.backend.dto.marketplace;

import java.time.Instant;

public class DisputeResponseDTO {

    private Long id;
    private Long receiptId;
    private String disputeReason;
    private String disputeStatus;
    private String raisedByUsername;
    private String resolvedByUsername;
    private String resolutionNotes;
    private Instant raisedAt;
    private Instant resolvedAt;

    public DisputeResponseDTO() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getReceiptId() { return receiptId; }
    public void setReceiptId(Long receiptId) { this.receiptId = receiptId; }

    public String getDisputeReason() { return disputeReason; }
    public void setDisputeReason(String disputeReason) { this.disputeReason = disputeReason; }

    public String getDisputeStatus() { return disputeStatus; }
    public void setDisputeStatus(String disputeStatus) { this.disputeStatus = disputeStatus; }

    public String getRaisedByUsername() { return raisedByUsername; }
    public void setRaisedByUsername(String raisedByUsername) { this.raisedByUsername = raisedByUsername; }

    public String getResolvedByUsername() { return resolvedByUsername; }
    public void setResolvedByUsername(String resolvedByUsername) { this.resolvedByUsername = resolvedByUsername; }

    public String getResolutionNotes() { return resolutionNotes; }
    public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }

    public Instant getRaisedAt() { return raisedAt; }
    public void setRaisedAt(Instant raisedAt) { this.raisedAt = raisedAt; }

    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
}
