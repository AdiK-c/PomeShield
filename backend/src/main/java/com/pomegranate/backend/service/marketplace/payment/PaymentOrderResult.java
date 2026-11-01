package com.pomegranate.backend.service.marketplace.payment;

public class PaymentOrderResult {
    private final String gatewayOrderId;
    private final long amountInPaise;
    private final String currency;
    private final String keyId;

    public PaymentOrderResult(String gatewayOrderId, long amountInPaise, String currency, String keyId) {
        this.gatewayOrderId = gatewayOrderId;
        this.amountInPaise = amountInPaise;
        this.currency = currency;
        this.keyId = keyId;
    }

    public String getGatewayOrderId() { return gatewayOrderId; }
    public long getAmountInPaise() { return amountInPaise; }
    public String getCurrency() { return currency; }
    public String getKeyId() { return keyId; }
}
