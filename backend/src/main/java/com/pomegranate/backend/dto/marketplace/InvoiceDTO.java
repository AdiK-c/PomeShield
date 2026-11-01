package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.OrderFulfillmentStatus;
import com.pomegranate.backend.entity.marketplace.OrderPaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class InvoiceDTO {

    private String invoiceNumber;
    private Instant invoiceDate;
    private Long orderId;
    private String orderNumber;
    private Instant orderDate;
    private Long quotationId;
    private int acceptedRevisionNumber;

    // Seller details
    private Long sellerId;
    private String sellerBusinessName;
    private String sellerStoreAddress;
    private String sellerDistrict;
    private String sellerTaluka;
    private String sellerPincode;
    private String sellerGstin;
    private String sellerGstStateCode;
    private String sellerTradeLicenseNumber;
    private String sellerContactName;
    private String sellerEmail;
    private String sellerPhone;

    // Buyer details
    private Long buyerId;
    private String buyerName;
    private String buyerEmail;
    private String buyerPhone;
    private String shippingAddress;
    private String deliveryDistrict;
    private String deliveryPincode;
    private String deliveryStateCode;

    // Line items
    private List<InvoiceItemDTO> items = new ArrayList<>();

    // Totals
    private BigDecimal subtotal = BigDecimal.ZERO;
    private BigDecimal cgstTotal = BigDecimal.ZERO;
    private BigDecimal sgstTotal = BigDecimal.ZERO;
    private BigDecimal utgstTotal = BigDecimal.ZERO;
    private BigDecimal igstTotal = BigDecimal.ZERO;
    private BigDecimal totalTax = BigDecimal.ZERO;
    private BigDecimal grandTotal = BigDecimal.ZERO;
    private long totalAmountInPaise;
    private long paidAmountInPaise;
    private String currency = "INR";
    private OrderPaymentStatus paymentStatus;
    private OrderFulfillmentStatus fulfillmentStatus;

    // Settlement Receipts (for offline or paid orders)
    private List<OfflineSettlementReceiptDTO> settlementReceipts = new ArrayList<>();

    public InvoiceDTO() {}

    public static class InvoiceItemDTO {
        private Long id;
        private Long productId;
        private String productName;
        private String hsnCode;
        private int quantity;
        private BigDecimal unitPrice;
        private String taxJurisdiction;
        private BigDecimal cgstRate = BigDecimal.ZERO;
        private BigDecimal sgstRate = BigDecimal.ZERO;
        private BigDecimal utgstRate = BigDecimal.ZERO;
        private BigDecimal igstRate = BigDecimal.ZERO;
        private BigDecimal cgstAmount = BigDecimal.ZERO;
        private BigDecimal sgstAmount = BigDecimal.ZERO;
        private BigDecimal utgstAmount = BigDecimal.ZERO;
        private BigDecimal igstAmount = BigDecimal.ZERO;
        private BigDecimal taxAmount = BigDecimal.ZERO;
        private BigDecimal taxableGross = BigDecimal.ZERO;
        private BigDecimal lineTotal = BigDecimal.ZERO;
        private String taxComponentLabel;

        public InvoiceItemDTO() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }

        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }

        public String getHsnCode() { return hsnCode; }
        public void setHsnCode(String hsnCode) { this.hsnCode = hsnCode; }

        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }

        public BigDecimal getUnitPrice() { return unitPrice; }
        public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

        public String getTaxJurisdiction() { return taxJurisdiction; }
        public void setTaxJurisdiction(String taxJurisdiction) { this.taxJurisdiction = taxJurisdiction; }

        public BigDecimal getCgstRate() { return cgstRate; }
        public void setCgstRate(BigDecimal cgstRate) { this.cgstRate = cgstRate; }

        public BigDecimal getSgstRate() { return sgstRate; }
        public void setSgstRate(BigDecimal sgstRate) { this.sgstRate = sgstRate; }

        public BigDecimal getUtgstRate() { return utgstRate; }
        public void setUtgstRate(BigDecimal utgstRate) { this.utgstRate = utgstRate; }

        public BigDecimal getIgstRate() { return igstRate; }
        public void setIgstRate(BigDecimal igstRate) { this.igstRate = igstRate; }

        public BigDecimal getCgstAmount() { return cgstAmount; }
        public void setCgstAmount(BigDecimal cgstAmount) { this.cgstAmount = cgstAmount; }

        public BigDecimal getSgstAmount() { return sgstAmount; }
        public void setSgstAmount(BigDecimal sgstAmount) { this.sgstAmount = sgstAmount; }

        public BigDecimal getUtgstAmount() { return utgstAmount; }
        public void setUtgstAmount(BigDecimal utgstAmount) { this.utgstAmount = utgstAmount; }

        public BigDecimal getIgstAmount() { return igstAmount; }
        public void setIgstAmount(BigDecimal igstAmount) { this.igstAmount = igstAmount; }

        public BigDecimal getTaxAmount() { return taxAmount; }
        public void setTaxAmount(BigDecimal taxAmount) { this.taxAmount = taxAmount; }

        public BigDecimal getTaxableGross() { return taxableGross; }
        public void setTaxableGross(BigDecimal taxableGross) { this.taxableGross = taxableGross; }

        public BigDecimal getLineTotal() { return lineTotal; }
        public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal; }

        public String getTaxComponentLabel() { return taxComponentLabel; }
        public void setTaxComponentLabel(String taxComponentLabel) { this.taxComponentLabel = taxComponentLabel; }
    }

    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }

    public Instant getInvoiceDate() { return invoiceDate; }
    public void setInvoiceDate(Instant invoiceDate) { this.invoiceDate = invoiceDate; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public String getOrderNumber() { return orderNumber; }
    public void setOrderNumber(String orderNumber) { this.orderNumber = orderNumber; }

    public Instant getOrderDate() { return orderDate; }
    public void setOrderDate(Instant orderDate) { this.orderDate = orderDate; }

    public Long getQuotationId() { return quotationId; }
    public void setQuotationId(Long quotationId) { this.quotationId = quotationId; }

    public int getAcceptedRevisionNumber() { return acceptedRevisionNumber; }
    public void setAcceptedRevisionNumber(int acceptedRevisionNumber) { this.acceptedRevisionNumber = acceptedRevisionNumber; }

    public Long getSellerId() { return sellerId; }
    public void setSellerId(Long sellerId) { this.sellerId = sellerId; }

    public String getSellerBusinessName() { return sellerBusinessName; }
    public void setSellerBusinessName(String sellerBusinessName) { this.sellerBusinessName = sellerBusinessName; }

    public String getSellerStoreAddress() { return sellerStoreAddress; }
    public void setSellerStoreAddress(String sellerStoreAddress) { this.sellerStoreAddress = sellerStoreAddress; }

    public String getSellerDistrict() { return sellerDistrict; }
    public void setSellerDistrict(String sellerDistrict) { this.sellerDistrict = sellerDistrict; }

    public String getSellerTaluka() { return sellerTaluka; }
    public void setSellerTaluka(String sellerTaluka) { this.sellerTaluka = sellerTaluka; }

    public String getSellerPincode() { return sellerPincode; }
    public void setSellerPincode(String sellerPincode) { this.sellerPincode = sellerPincode; }

    public String getSellerGstin() { return sellerGstin; }
    public void setSellerGstin(String sellerGstin) { this.sellerGstin = sellerGstin; }

    public String getSellerGstStateCode() { return sellerGstStateCode; }
    public void setSellerGstStateCode(String sellerGstStateCode) { this.sellerGstStateCode = sellerGstStateCode; }

    public String getSellerTradeLicenseNumber() { return sellerTradeLicenseNumber; }
    public void setSellerTradeLicenseNumber(String sellerTradeLicenseNumber) { this.sellerTradeLicenseNumber = sellerTradeLicenseNumber; }

    public String getSellerContactName() { return sellerContactName; }
    public void setSellerContactName(String sellerContactName) { this.sellerContactName = sellerContactName; }

    public String getSellerEmail() { return sellerEmail; }
    public void setSellerEmail(String sellerEmail) { this.sellerEmail = sellerEmail; }

    public String getSellerPhone() { return sellerPhone; }
    public void setSellerPhone(String sellerPhone) { this.sellerPhone = sellerPhone; }

    public Long getBuyerId() { return buyerId; }
    public void setBuyerId(Long buyerId) { this.buyerId = buyerId; }

    public String getBuyerName() { return buyerName; }
    public void setBuyerName(String buyerName) { this.buyerName = buyerName; }

    public String getBuyerEmail() { return buyerEmail; }
    public void setBuyerEmail(String buyerEmail) { this.buyerEmail = buyerEmail; }

    public String getBuyerPhone() { return buyerPhone; }
    public void setBuyerPhone(String buyerPhone) { this.buyerPhone = buyerPhone; }

    public String getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }

    public String getDeliveryDistrict() { return deliveryDistrict; }
    public void setDeliveryDistrict(String deliveryDistrict) { this.deliveryDistrict = deliveryDistrict; }

    public String getDeliveryPincode() { return deliveryPincode; }
    public void setDeliveryPincode(String deliveryPincode) { this.deliveryPincode = deliveryPincode; }

    public String getDeliveryStateCode() { return deliveryStateCode; }
    public void setDeliveryStateCode(String deliveryStateCode) { this.deliveryStateCode = deliveryStateCode; }

    public List<InvoiceItemDTO> getItems() { return items; }
    public void setItems(List<InvoiceItemDTO> items) { this.items = items; }

    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }

    public BigDecimal getCgstTotal() { return cgstTotal; }
    public void setCgstTotal(BigDecimal cgstTotal) { this.cgstTotal = cgstTotal; }

    public BigDecimal getSgstTotal() { return sgstTotal; }
    public void setSgstTotal(BigDecimal sgstTotal) { this.sgstTotal = sgstTotal; }

    public BigDecimal getUtgstTotal() { return utgstTotal; }
    public void setUtgstTotal(BigDecimal utgstTotal) { this.utgstTotal = utgstTotal; }

    public BigDecimal getIgstTotal() { return igstTotal; }
    public void setIgstTotal(BigDecimal igstTotal) { this.igstTotal = igstTotal; }

    public BigDecimal getTotalTax() { return totalTax; }
    public void setTotalTax(BigDecimal totalTax) { this.totalTax = totalTax; }

    public BigDecimal getGrandTotal() { return grandTotal; }
    public void setGrandTotal(BigDecimal grandTotal) { this.grandTotal = grandTotal; }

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

    public List<OfflineSettlementReceiptDTO> getSettlementReceipts() { return settlementReceipts; }
    public void setSettlementReceipts(List<OfflineSettlementReceiptDTO> settlementReceipts) { this.settlementReceipts = settlementReceipts; }
}
