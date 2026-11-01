package com.pomegranate.backend.dto.marketplace;

import jakarta.validation.constraints.NotBlank;

public class DisputeResolveRequest {

    @NotBlank(message = "disputeStatus is required (RESOLVED or REJECTED)")
    private String disputeStatus;

    private String resolutionNotes;

    public DisputeResolveRequest() {}

    public String getDisputeStatus() { return disputeStatus; }
    public void setDisputeStatus(String disputeStatus) { this.disputeStatus = disputeStatus; }

    public String getResolutionNotes() { return resolutionNotes; }
    public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }
}
