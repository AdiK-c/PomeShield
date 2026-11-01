package com.pomegranate.backend.dto.marketplace;

import jakarta.validation.constraints.NotNull;

public class PaymentInitiateRequest {

    @NotNull(message = "orderId is required")
    private Long orderId;

    private String gatewayName = "RAZORPAY";

    private String paymentMethod = "ONLINE_GATEWAY";

    public PaymentInitiateRequest() {}

    public PaymentInitiateRequest(Long orderId, String gatewayName) {
        this.orderId = orderId;
        this.gatewayName = gatewayName;
        this.paymentMethod = "ONLINE_GATEWAY";
    }

    public PaymentInitiateRequest(Long orderId, String gatewayName, String paymentMethod) {
        this.orderId = orderId;
        this.gatewayName = gatewayName;
        this.paymentMethod = paymentMethod;
    }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public String getGatewayName() { return gatewayName; }
    public void setGatewayName(String gatewayName) { this.gatewayName = gatewayName; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
}
