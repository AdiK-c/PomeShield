package com.pomegranate.backend.entity.marketplace;

import com.pomegranate.backend.entity.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "payment_reconciliation_corrections")
public class PaymentReconciliationCorrection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prior_resolution_id", nullable = false)
    private PaymentReconciliationResolution priorResolution;

    @Column(name = "correction_type", nullable = false, length = 64)
    private String correctionType;

    @Column(name = "correction_reason", nullable = false)
    private String correctionReason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "corrected_by_user_id", nullable = false)
    private User correctedByUser;

    @Column(name = "corrected_at", nullable = false)
    private Instant correctedAt = Instant.now();

    public PaymentReconciliationCorrection() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public PaymentReconciliationResolution getPriorResolution() { return priorResolution; }
    public void setPriorResolution(PaymentReconciliationResolution priorResolution) { this.priorResolution = priorResolution; }

    public String getCorrectionType() { return correctionType; }
    public void setCorrectionType(String correctionType) { this.correctionType = correctionType; }

    public String getCorrectionReason() { return correctionReason; }
    public void setCorrectionReason(String correctionReason) { this.correctionReason = correctionReason; }

    public User getCorrectedByUser() { return correctedByUser; }
    public void setCorrectedByUser(User correctedByUser) { this.correctedByUser = correctedByUser; }

    public Instant getCorrectedAt() { return correctedAt; }
    public void setCorrectedAt(Instant correctedAt) { this.correctedAt = correctedAt; }
}
