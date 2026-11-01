package com.pomegranate.backend.dto.marketplace;

import java.time.Instant;
import java.util.UUID;

public class RefundResponseDTO {

    private Long id;
    private Long paymentAttemptId;
    private UUID refundRequestId;
    private String gatewayRefundId;
    private long amountInPaise;
    private String status;
    private String reason;
    private Instant initiatedAt;
    private Instant completedAt;

    public RefundResponseDTO() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getPaymentAttemptId() { return paymentAttemptId; }
    public void setPaymentAttemptId(Long paymentAttemptId) { this.paymentAttemptId = paymentAttemptId; }

    public UUID getRefundRequestId() { return refundRequestId; }
    public void setRefundRequestId(UUID refundRequestId) { this.refundRequestId = refundRequestId; }

    public String getGatewayRefundId() { return gatewayRefundId; }
    public void setGatewayRefundId(String gatewayRefundId) { this.gatewayRefundId = gatewayRefundId; }

    public long getAmountInPaise() { return amountInPaise; }
    public void setAmountInPaise(long amountInPaise) { this.amountInPaise = amountInPaise; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public Instant getInitiatedAt() { return initiatedAt; }
    public void setInitiatedAt(Instant initiatedAt) { this.initiatedAt = initiatedAt; }

    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}
