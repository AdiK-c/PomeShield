package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.QuotationRevisionStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class QuotationRevisionDTO {

    private int revisionNumber;
    private QuotationRevisionStatus status;
    private BigDecimal subtotal;
    private BigDecimal taxTotal;
    private BigDecimal grandTotal;
    private Instant validUntil;
    private String notes;
    private Instant createdAt;
    private List<QuotationItemDTO> items;

    public QuotationRevisionDTO() {}

    public int getRevisionNumber() { return revisionNumber; }
    public void setRevisionNumber(int revisionNumber) { this.revisionNumber = revisionNumber; }

    public QuotationRevisionStatus getStatus() { return status; }
    public void setStatus(QuotationRevisionStatus status) { this.status = status; }

    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }

    public BigDecimal getTaxTotal() { return taxTotal; }
    public void setTaxTotal(BigDecimal taxTotal) { this.taxTotal = taxTotal; }

    public BigDecimal getGrandTotal() { return grandTotal; }
    public void setGrandTotal(BigDecimal grandTotal) { this.grandTotal = grandTotal; }

    public Instant getValidUntil() { return validUntil; }
    public void setValidUntil(Instant validUntil) { this.validUntil = validUntil; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public List<QuotationItemDTO> getItems() { return items; }
    public void setItems(List<QuotationItemDTO> items) { this.items = items; }
}
