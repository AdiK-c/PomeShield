package com.pomegranate.backend.entity.marketplace;

import com.pomegranate.backend.entity.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "payment_reconciliation_resolutions")
public class PaymentReconciliationResolution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "discrepancy_id", nullable = false)
    private PaymentReconciliationDiscrepancy discrepancy;

    @Column(name = "action_taken", nullable = false, length = 64)
    private String actionTaken;

    @Column(name = "resolution_result", nullable = false, length = 64)
    private String resolutionResult;

    @Column(name = "supporting_evidence_url", length = 255)
    private String supportingEvidenceUrl;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resolved_by_user_id", nullable = false)
    private User resolvedByUser;

    @Column(name = "resolution_notes", nullable = false)
    private String resolutionNotes;

    @Column(name = "resolved_at", nullable = false)
    private Instant resolvedAt = Instant.now();

    public PaymentReconciliationResolution() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public PaymentReconciliationDiscrepancy getDiscrepancy() { return discrepancy; }
    public void setDiscrepancy(PaymentReconciliationDiscrepancy discrepancy) { this.discrepancy = discrepancy; }

    public String getActionTaken() { return actionTaken; }
    public void setActionTaken(String actionTaken) { this.actionTaken = actionTaken; }

    public String getResolutionResult() { return resolutionResult; }
    public void setResolutionResult(String resolutionResult) { this.resolutionResult = resolutionResult; }

    public String getSupportingEvidenceUrl() { return supportingEvidenceUrl; }
    public void setSupportingEvidenceUrl(String supportingEvidenceUrl) { this.supportingEvidenceUrl = supportingEvidenceUrl; }

    public User getResolvedByUser() { return resolvedByUser; }
    public void setResolvedByUser(User resolvedByUser) { this.resolvedByUser = resolvedByUser; }

    public String getResolutionNotes() { return resolutionNotes; }
    public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }

    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
}
