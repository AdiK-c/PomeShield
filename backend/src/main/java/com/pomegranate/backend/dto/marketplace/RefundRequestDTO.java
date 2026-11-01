package com.pomegranate.backend.dto.marketplace;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class RefundRequestDTO {

    @NotNull(message = "paymentAttemptId is required")
    private Long paymentAttemptId;

    @Min(value = 1, message = "amountInPaise must be greater than zero")
    private long amountInPaise;

    @NotBlank(message = "reason is required")
    private String reason; // STOCK_DEPLETED_LATE_PAYMENT, CUSTOMER_RETURN, ORDER_CANCELLED, SELLER_DEFICIT

    public RefundRequestDTO() {}

    public Long getPaymentAttemptId() { return paymentAttemptId; }
    public void setPaymentAttemptId(Long paymentAttemptId) { this.paymentAttemptId = paymentAttemptId; }

    public long getAmountInPaise() { return amountInPaise; }
    public void setAmountInPaise(long amountInPaise) { this.amountInPaise = amountInPaise; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
