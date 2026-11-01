package com.pomegranate.backend.dto.marketplace;

import java.util.List;

public class AdminPaymentSummaryDTO {

    private long totalCapturedAmountInPaise;
    private long pendingPaymentAmountInPaise;
    private long failedPaymentCount;
    private long successfulPaymentCount;
    private long refundedAmountInPaise;
    private List<PaymentAttemptDTO> payments;

    public AdminPaymentSummaryDTO() {}

    public long getTotalCapturedAmountInPaise() { return totalCapturedAmountInPaise; }
    public void setTotalCapturedAmountInPaise(long totalCapturedAmountInPaise) { this.totalCapturedAmountInPaise = totalCapturedAmountInPaise; }

    public long getPendingPaymentAmountInPaise() { return pendingPaymentAmountInPaise; }
    public void setPendingPaymentAmountInPaise(long pendingPaymentAmountInPaise) { this.pendingPaymentAmountInPaise = pendingPaymentAmountInPaise; }

    public long getFailedPaymentCount() { return failedPaymentCount; }
    public void setFailedPaymentCount(long failedPaymentCount) { this.failedPaymentCount = failedPaymentCount; }

    public long getSuccessfulPaymentCount() { return successfulPaymentCount; }
    public void setSuccessfulPaymentCount(long successfulPaymentCount) { this.successfulPaymentCount = successfulPaymentCount; }

    public long getRefundedAmountInPaise() { return refundedAmountInPaise; }
    public void setRefundedAmountInPaise(long refundedAmountInPaise) { this.refundedAmountInPaise = refundedAmountInPaise; }

    public List<PaymentAttemptDTO> getPayments() { return payments; }
    public void setPayments(List<PaymentAttemptDTO> payments) { this.payments = payments; }
}
