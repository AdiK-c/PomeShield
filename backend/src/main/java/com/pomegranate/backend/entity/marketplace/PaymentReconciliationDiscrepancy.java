package com.pomegranate.backend.entity.marketplace;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;

@Entity
@Table(name = "payment_reconciliation_discrepancies")
public class PaymentReconciliationDiscrepancy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_attempt_id", nullable = false)
    private PaymentAttempt paymentAttempt;

    @Column(name = "event_id", length = 128)
    private String eventId;

    @Column(name = "mismatch_type", nullable = false, length = 64)
    private String mismatchType;

    @Column(name = "expected_value", nullable = false)
    private String expectedValue;

    @Column(name = "received_value", nullable = false)
    private String receivedValue;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_payload", nullable = false, columnDefinition = "jsonb")
    private String rawPayload;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public PaymentReconciliationDiscrepancy() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public PaymentAttempt getPaymentAttempt() { return paymentAttempt; }
    public void setPaymentAttempt(PaymentAttempt paymentAttempt) { this.paymentAttempt = paymentAttempt; }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }

    public String getMismatchType() { return mismatchType; }
    public void setMismatchType(String mismatchType) { this.mismatchType = mismatchType; }

    public String getExpectedValue() { return expectedValue; }
    public void setExpectedValue(String expectedValue) { this.expectedValue = expectedValue; }

    public String getReceivedValue() { return receivedValue; }
    public void setReceivedValue(String receivedValue) { this.receivedValue = receivedValue; }

    public String getRawPayload() { return rawPayload; }
    public void setRawPayload(String rawPayload) { this.rawPayload = rawPayload; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
