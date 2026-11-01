package com.pomegranate.backend.entity.marketplace;

import com.pomegranate.backend.entity.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "order_settlement_receipts",
       uniqueConstraints = @UniqueConstraint(name = "uq_settlement_reference", columnNames = {"settlement_type", "settlement_reference"}))
public class OrderSettlementReceipt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private Seller seller;

    @Column(name = "settlement_type", nullable = false, length = 32)
    private String settlementType; // UPI_DIRECT, BANK_TRANSFER_NEFT_RTGS, CASH_ON_DELIVERY

    @Column(name = "settlement_reference", nullable = false, length = 64)
    private String settlementReference;

    @Column(name = "amount_in_paise", nullable = false)
    private long amountInPaise;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "INR";

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "confirmed_by_user_id", nullable = false)
    private User confirmedByUser;

    @Column(name = "receipt_document_url", length = 255)
    private String receiptDocumentUrl;

    @Column(name = "confirmed_at", nullable = false)
    private Instant confirmedAt = Instant.now();

    public OrderSettlementReceipt() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }

    public Seller getSeller() { return seller; }
    public void setSeller(Seller seller) { this.seller = seller; }

    public String getSettlementType() { return settlementType; }
    public void setSettlementType(String settlementType) { this.settlementType = settlementType; }

    public String getSettlementReference() { return settlementReference; }
    public void setSettlementReference(String settlementReference) { this.settlementReference = settlementReference; }

    public long getAmountInPaise() { return amountInPaise; }
    public void setAmountInPaise(long amountInPaise) { this.amountInPaise = amountInPaise; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public User getConfirmedByUser() { return confirmedByUser; }
    public void setConfirmedByUser(User confirmedByUser) { this.confirmedByUser = confirmedByUser; }

    public String getReceiptDocumentUrl() { return receiptDocumentUrl; }
    public void setReceiptDocumentUrl(String receiptDocumentUrl) { this.receiptDocumentUrl = receiptDocumentUrl; }

    public Instant getConfirmedAt() { return confirmedAt; }
    public void setConfirmedAt(Instant confirmedAt) { this.confirmedAt = confirmedAt; }
}
