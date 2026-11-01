package com.pomegranate.backend.dto.marketplace;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class AddLineItemRequest {

    @NotNull(message = "sellerInventoryId is required")
    private Long sellerInventoryId;

    @NotNull(message = "productId is required")
    private Long productId;

    @Min(value = 1, message = "quantity must be at least 1")
    private int quantity;

    @NotNull(message = "unitPrice is required")
    @DecimalMin(value = "0.01", message = "unitPrice must be greater than zero")
    private BigDecimal unitPrice;

    @NotBlank(message = "hsnCode is required")
    private String hsnCode;

    private String notes;

    public AddLineItemRequest() {}

    public AddLineItemRequest(Long sellerInventoryId, Long productId, int quantity, BigDecimal unitPrice, String hsnCode, String notes) {
        this.sellerInventoryId = sellerInventoryId;
        this.productId = productId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.hsnCode = hsnCode;
        this.notes = notes;
    }

    public Long getSellerInventoryId() { return sellerInventoryId; }
    public void setSellerInventoryId(Long sellerInventoryId) { this.sellerInventoryId = sellerInventoryId; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    public String getHSNCode() { return hsnCode; }
    public void setHSNCode(String hsnCode) { this.hsnCode = hsnCode; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
