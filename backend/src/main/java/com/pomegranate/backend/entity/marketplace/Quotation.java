package com.pomegranate.backend.entity.marketplace;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "quotations",
       uniqueConstraints = @UniqueConstraint(name = "uq_quotation_per_match", columnNames = {"treatment_request_id", "seller_id"}))
public class Quotation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "treatment_request_id", nullable = false)
    private TreatmentRequest treatmentRequest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private Seller seller;

    @Column(name = "accepted_revision_number")
    private Integer acceptedRevisionNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private QuotationStatus status = QuotationStatus.DRAFT;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public Quotation() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public TreatmentRequest getTreatmentRequest() {
        return treatmentRequest;
    }

    public void setTreatmentRequest(TreatmentRequest treatmentRequest) {
        this.treatmentRequest = treatmentRequest;
    }

    public Seller getSeller() {
        return seller;
    }

    public void setSeller(Seller seller) {
        this.seller = seller;
    }

    public Integer getAcceptedRevisionNumber() {
        return acceptedRevisionNumber;
    }

    public void setAcceptedRevisionNumber(Integer acceptedRevisionNumber) {
        this.acceptedRevisionNumber = acceptedRevisionNumber;
    }

    public QuotationStatus getStatus() {
        return status;
    }

    public void setStatus(QuotationStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
