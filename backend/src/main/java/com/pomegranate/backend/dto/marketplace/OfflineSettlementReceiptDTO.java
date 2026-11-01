package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.OrderFulfillmentStatus;
import com.pomegranate.backend.entity.marketplace.OrderPaymentStatus;
import java.time.Instant;

public class OfflineSettlementReceiptDTO {

    private String receiptNumber;
    private Long orderId;
    private String orderNumber;
    private long totalAmountInPaise;
    private long amountPaidInPaise;
    private OrderPaymentStatus paymentStatus;
    private OrderFulfillmentStatus fulfillmentStatus;
    private Instant settledAt;
    private String referenceNote;

    public OfflineSettlementReceiptDTO() {}

    public String getReceiptNumber() { return receiptNumber; }
    public void setReceiptNumber(String receiptNumber) { this.receiptNumber = receiptNumber; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }

    public long getTotalAmountInPaise() { return totalAmountInPaise; }
    public void setTotalAmountInPaise(long totalAmountInPaise) { this.totalAmountInPaise = totalAmountInPaise; }

    public long getAmountPaidInPaise() { return amountPaidInPaise; }
    public void setAmountPaidInPaise(long amountPaidInPaise) { this.amountPaidInPaise = amountPaidInPaise; }

    public OrderPaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(OrderPaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }

    public OrderFulfillmentStatus getFulfillmentStatus() { return fulfillmentStatus; }
    public void setFulfillmentStatus(OrderFulfillmentStatus fulfillmentStatus) { this.fulfillmentStatus = fulfillmentStatus; }

    public Instant getSettledAt() { return settledAt; }
    public void setSettledAt(Instant settledAt) { this.settledAt = settledAt; }

    public String getReferenceNote() { return referenceNote; }
    public void setReferenceNote(String referenceNote) { this.referenceNote = referenceNote; }
}
