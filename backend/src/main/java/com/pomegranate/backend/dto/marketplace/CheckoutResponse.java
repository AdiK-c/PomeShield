package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.OrderFulfillmentStatus;
import com.pomegranate.backend.entity.marketplace.OrderPaymentStatus;
import java.time.Instant;
import java.util.List;

public class CheckoutResponse {

    private Long orderId;
    private String orderNumber;
    private Long quotationId;
    private int acceptedRevisionNumber;
    private long totalAmountInPaise;
    private long paidAmountInPaise;
    private String currency;
    private OrderPaymentStatus paymentStatus;
    private OrderFulfillmentStatus fulfillmentStatus;
    private String shippingAddress;
    private String contactPhone;
    private String trackingNumber;
    private String cancellationReason;
    private Instant createdAt;
    private List<QuotationItemDTO> items;

    public CheckoutResponse() {}

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }

    public Long getQuotationId() { return quotationId; }
    public void setQuotationId(Long quotationId) { this.quotationId = quotationId; }

    public int getAcceptedRevisionNumber() { return acceptedRevisionNumber; }
    public void setAcceptedRevisionNumber(int acceptedRevisionNumber) { this.acceptedRevisionNumber = acceptedRevisionNumber; }

    public long getTotalAmountInPaise() { return totalAmountInPaise; }
    public void setTotalAmountInPaise(long totalAmountInPaise) { this.totalAmountInPaise = totalAmountInPaise; }

    public long getPaidAmountInPaise() { return paidAmountInPaise; }
    public void setPaidAmountInPaise(long paidAmountInPaise) { this.paidAmountInPaise = paidAmountInPaise; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public OrderPaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(OrderPaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }

    public OrderFulfillmentStatus getFulfillmentStatus() { return fulfillmentStatus; }
    public void setFulfillmentStatus(OrderFulfillmentStatus fulfillmentStatus) { this.fulfillmentStatus = fulfillmentStatus; }

    public String getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }

    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }

    public String getTrackingNumber() { return trackingNumber; }
    public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }

    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public List<QuotationItemDTO> getItems() { return items; }
    public void setItems(List<QuotationItemDTO> items) { this.items = items; }
}
