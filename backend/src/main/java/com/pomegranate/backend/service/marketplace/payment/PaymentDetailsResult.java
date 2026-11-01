package com.pomegranate.backend.service.marketplace.payment;

public class PaymentDetailsResult {
    private final String paymentId;
    private final String orderId;
    private final String status; // authorized, captured, failed
    private final long amountInPaise;
    private final String currency;

    public PaymentDetailsResult(String paymentId, String orderId, String status, long amountInPaise, String currency) {
        this.paymentId = paymentId;
        this.orderId = orderId;
        this.status = status;
        this.amountInPaise = amountInPaise;
        this.currency = currency;
    }

    public String getPaymentId() { return paymentId; }
    public String getOrderId() { return orderId; }
    public String getStatus() { return status; }
    public long getAmountInPaise() { return amountInPaise; }
    public String getCurrency() { return currency; }
}
