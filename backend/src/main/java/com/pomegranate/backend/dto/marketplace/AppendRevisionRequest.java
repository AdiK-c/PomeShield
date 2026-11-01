package com.pomegranate.backend.dto.marketplace;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.time.Instant;
import java.util.List;

public class AppendRevisionRequest {

    private String notes;

    private Instant validUntil;

    @Valid
    @NotEmpty(message = "Revision must have at least one line item")
    private List<AddLineItemRequest> items;

    public AppendRevisionRequest() {}

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Instant getValidUntil() { return validUntil; }
    public void setValidUntil(Instant validUntil) { this.validUntil = validUntil; }

    public List<AddLineItemRequest> getItems() { return items; }
    public void setItems(List<AddLineItemRequest> items) { this.items = items; }
}
