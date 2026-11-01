package com.pomegranate.backend.service.marketplace.payment;

public class RefundResult {
    private final boolean success;
    private final String gatewayRefundId;
    private final String status;
    private final String errorMessage;

    public RefundResult(boolean success, String gatewayRefundId, String status, String errorMessage) {
        this.success = success;
        this.gatewayRefundId = gatewayRefundId;
        this.status = status;
        this.errorMessage = errorMessage;
    }

    public boolean isSuccess() { return success; }
    public String getGatewayRefundId() { return gatewayRefundId; }
    public String getStatus() { return status; }
    public String getErrorMessage() { return errorMessage; }
}
