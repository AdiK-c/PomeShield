package com.pomegranate.backend.dto.marketplace;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public class CreateQuotationDraftRequest {

    private Long treatmentRequestId;

    @NotNull(message = "farmerUserId is required")
    private Long farmerUserId;

    private String notes;

    private Instant validUntil;

    @Valid
    @NotEmpty(message = "Quotation must have at least one line item")
    private List<AddLineItemRequest> items;

    public CreateQuotationDraftRequest() {}

    public Long getTreatmentRequestId() { return treatmentRequestId; }
    public void setTreatmentRequestId(Long treatmentRequestId) { this.treatmentRequestId = treatmentRequestId; }

    public Long getFarmerUserId() { return farmerUserId; }
    public void setFarmerUserId(Long farmerUserId) { this.farmerUserId = farmerUserId; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Instant getValidUntil() { return validUntil; }
    public void setValidUntil(Instant validUntil) { this.validUntil = validUntil; }

    public List<AddLineItemRequest> getItems() { return items; }
    public void setItems(List<AddLineItemRequest> items) { this.items = items; }
}
