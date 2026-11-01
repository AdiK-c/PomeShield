package com.pomegranate.backend.entity.marketplace;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "treatment_request_seller_matches",
       uniqueConstraints = @UniqueConstraint(name = "uk_tr_seller_match", columnNames = {"treatment_request_id", "seller_id"}))
public class TreatmentRequestSellerMatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "treatment_request_id", nullable = false)
    private TreatmentRequest treatmentRequest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private Seller seller;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "matched_category_id", nullable = false)
    private ProductCategory matchedCategory;

    @Enumerated(EnumType.STRING)
    @Column(name = "match_status", nullable = false, length = 30)
    private SellerMatchStatus matchStatus = SellerMatchStatus.MATCHED;

    @Column(name = "distance_km")
    private Double distanceKm;

    @Column(name = "seller_response_notes", columnDefinition = "TEXT")
    private String sellerResponseNotes;

    @Column(name = "seller_responded_at")
    private Instant sellerRespondedAt;

    @Column(name = "matched_at", nullable = false, updatable = false)
    private Instant matchedAt = Instant.now();

    public TreatmentRequestSellerMatch() {}

    public TreatmentRequestSellerMatch(TreatmentRequest treatmentRequest, Seller seller, ProductCategory matchedCategory, Double distanceKm) {
        this.treatmentRequest = treatmentRequest;
        this.seller = seller;
        this.matchedCategory = matchedCategory;
        this.distanceKm = distanceKm;
        this.matchStatus = SellerMatchStatus.MATCHED;
        this.matchedAt = Instant.now();
    }

    @PrePersist
    public void prePersist() {
        if (matchedAt == null) {
            matchedAt = Instant.now();
        }
    }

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

    public ProductCategory getMatchedCategory() {
        return matchedCategory;
    }

    public void setMatchedCategory(ProductCategory matchedCategory) {
        this.matchedCategory = matchedCategory;
    }

    public SellerMatchStatus getMatchStatus() {
        return matchStatus;
    }

    public void setMatchStatus(SellerMatchStatus matchStatus) {
        this.matchStatus = matchStatus;
    }

    public Double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(Double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public String getSellerResponseNotes() {
        return sellerResponseNotes;
    }

    public void setSellerResponseNotes(String sellerResponseNotes) {
        this.sellerResponseNotes = sellerResponseNotes;
    }

    public Instant getSellerRespondedAt() {
        return sellerRespondedAt;
    }

    public void setSellerRespondedAt(Instant sellerRespondedAt) {
        this.sellerRespondedAt = sellerRespondedAt;
    }

    public Instant getMatchedAt() {
        return matchedAt;
    }

    public void setMatchedAt(Instant matchedAt) {
        this.matchedAt = matchedAt;
    }
}
