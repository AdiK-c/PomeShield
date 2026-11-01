package com.pomegranate.backend.dto.marketplace;

import jakarta.validation.constraints.Min;

public class AcceptRevisionRequest {

    @Min(value = 1, message = "revisionNumber must be at least 1")
    private int revisionNumber;

    public AcceptRevisionRequest() {}

    public AcceptRevisionRequest(int revisionNumber) {
        this.revisionNumber = revisionNumber;
    }

    public int getRevisionNumber() { return revisionNumber; }
    public void setRevisionNumber(int revisionNumber) { this.revisionNumber = revisionNumber; }
}
