package com.pomegranate.backend.dto.marketplace;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public class InventoryStockUpdateRequest {

    @NotNull(message = "Stock quantity is required")
    @Min(value = 0, message = "Stock quantity cannot be negative")
    private Integer stockQuantity;

    @DecimalMin(value = "0.01", message = "MRP must be greater than zero")
    private BigDecimal mrpInr;

    @DecimalMin(value = "0.01", message = "Selling price must be greater than zero")
    private BigDecimal sellingPriceInr;

    @Size(max = 100, message = "Batch number cannot exceed 100 characters")
    private String batchNumber;

    private LocalDate expiryDate;

    private Boolean available;

    private Long version;

    public InventoryStockUpdateRequest() {}

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public Integer getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public BigDecimal getMrpInr() {
        return mrpInr;
    }

    public void setMrpInr(BigDecimal mrpInr) {
        this.mrpInr = mrpInr;
    }

    public BigDecimal getSellingPriceInr() {
        return sellingPriceInr;
    }

    public void setSellingPriceInr(BigDecimal sellingPriceInr) {
        this.sellingPriceInr = sellingPriceInr;
    }

    public String getBatchNumber() {
        return batchNumber;
    }

    public void setBatchNumber(String batchNumber) {
        this.batchNumber = batchNumber;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public Boolean getAvailable() {
        return available;
    }

    public void setAvailable(Boolean available) {
        this.available = available;
    }
}
