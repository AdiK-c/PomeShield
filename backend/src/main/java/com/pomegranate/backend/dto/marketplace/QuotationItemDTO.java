package com.pomegranate.backend.dto.marketplace;

import java.math.BigDecimal;

public class QuotationItemDTO {

    private Long id;
    private Long sellerInventoryId;
    private Long productId;
    private String productName;
    private int quantity;
    private BigDecimal unitPrice;
    private String hsnCode;
    private String taxJurisdiction = "DEFAULT";
    private BigDecimal cgstRate = BigDecimal.ZERO;
    private BigDecimal sgstRate = BigDecimal.ZERO;
    private BigDecimal utgstRate = BigDecimal.ZERO;
    private BigDecimal igstRate = BigDecimal.ZERO;
    private BigDecimal taxRate;
    private BigDecimal taxAmount;
    private BigDecimal lineTotal;
    private String taxComponentLabel;
    private String notes;

    public QuotationItemDTO() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSellerInventoryId() { return sellerInventoryId; }
    public void setSellerInventoryId(Long sellerInventoryId) { this.sellerInventoryId = sellerInventoryId; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public String getHsnCode() { return hsnCode; }
    public void setHsnCode(String hsnCode) { this.hsnCode = hsnCode; }

    public String getTaxJurisdiction() { return taxJurisdiction; }
    public void setTaxJurisdiction(String taxJurisdiction) { this.taxJurisdiction = taxJurisdiction; }

    public BigDecimal getCgstRate() { return cgstRate; }
    public void setCgstRate(BigDecimal cgstRate) { this.cgstRate = cgstRate; }

    public BigDecimal getSgstRate() { return sgstRate; }
    public void setSgstRate(BigDecimal sgstRate) { this.sgstRate = sgstRate; }

    public BigDecimal getUtgstRate() { return utgstRate; }
    public void setUtgstRate(BigDecimal utgstRate) { this.utgstRate = utgstRate; }

    public BigDecimal getIgstRate() { return igstRate; }
    public void setIgstRate(BigDecimal igstRate) { this.igstRate = igstRate; }

    public BigDecimal getTaxRate() { return taxRate; }
    public void setTaxRate(BigDecimal taxRate) { this.taxRate = taxRate; }

    public BigDecimal getTaxAmount() { return taxAmount; }
    public void setTaxAmount(BigDecimal taxAmount) { this.taxAmount = taxAmount; }

    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }

    public String getTaxComponentLabel() { return taxComponentLabel; }
    public void setTaxComponentLabel(String taxComponentLabel) { this.taxComponentLabel = taxComponentLabel; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
