package com.pomegranate.backend.entity.marketplace;

import com.pomegranate.backend.entity.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "farmer_consents")
public class FarmerConsent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "treatment_request_id", nullable = false)
    private TreatmentRequest treatmentRequest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_user_id", nullable = false)
    private User farmerUser;

    @Column(name = "purpose", nullable = false, length = 255)
    private String purpose = "Seller Treatment Quotation and Sourcing";

    @Column(name = "share_problem_description", nullable = false)
    private boolean shareProblemDescription = true;

    @Column(name = "share_location", nullable = false)
    private boolean shareLocation = true;

    @Column(name = "share_phone_number", nullable = false)
    private boolean sharePhoneNumber = false;

    @Column(name = "share_exact_address", nullable = false)
    private boolean shareExactAddress = false;

    @Column(name = "share_diagnosis_summary", nullable = false)
    private boolean shareDiagnosisSummary = false;

    @Column(name = "share_crop_images", nullable = false)
    private boolean shareCropImages = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ConsentStatus status = ConsentStatus.ACTIVE;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "granted_at", nullable = false)
    private Instant grantedAt = Instant.now();

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "revocation_reason", columnDefinition = "TEXT")
    private String revocationReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public FarmerConsent() {}

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (grantedAt == null) {
            grantedAt = Instant.now();
        }
    }

    public boolean isCurrentlyActive() {
        return this.status == ConsentStatus.ACTIVE
                && this.expiresAt != null
                && this.expiresAt.isAfter(Instant.now())
                && this.revokedAt == null;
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

    public User getFarmerUser() {
        return farmerUser;
    }

    public void setFarmerUser(User farmerUser) {
        this.farmerUser = farmerUser;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public boolean isShareProblemDescription() {
        return shareProblemDescription;
    }

    public void setShareProblemDescription(boolean shareProblemDescription) {
        this.shareProblemDescription = shareProblemDescription;
    }

    public boolean isShareLocation() {
        return shareLocation;
    }

    public void setShareLocation(boolean shareLocation) {
        this.shareLocation = shareLocation;
    }

    public boolean isSharePhoneNumber() {
        return sharePhoneNumber;
    }

    public void setSharePhoneNumber(boolean sharePhoneNumber) {
        this.sharePhoneNumber = sharePhoneNumber;
    }

    public boolean isShareExactAddress() {
        return shareExactAddress;
    }

    public void setShareExactAddress(boolean shareExactAddress) {
        this.shareExactAddress = shareExactAddress;
    }

    public boolean isShareDiagnosisSummary() {
        return shareDiagnosisSummary;
    }

    public void setShareDiagnosisSummary(boolean shareDiagnosisSummary) {
        this.shareDiagnosisSummary = shareDiagnosisSummary;
    }

    public boolean isShareCropImages() {
        return shareCropImages;
    }

    public void setShareCropImages(boolean shareCropImages) {
        this.shareCropImages = shareCropImages;
    }

    public ConsentStatus getStatus() {
        return status;
    }

    public void setStatus(ConsentStatus status) {
        this.status = status;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public Instant getGrantedAt() {
        return grantedAt;
    }

    public void setGrantedAt(Instant grantedAt) {
        this.grantedAt = grantedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public void setRevokedAt(Instant revokedAt) {
        this.revokedAt = revokedAt;
    }

    public String getRevocationReason() {
        return revocationReason;
    }

    public void setRevocationReason(String revocationReason) {
        this.revocationReason = revocationReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
