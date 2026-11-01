package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.LicenseType;
import com.pomegranate.backend.entity.marketplace.SellerLicense;

import java.time.Instant;
import java.time.LocalDate;

public class SellerLicenseResponse {

    private Long id;
    private Long applicationId;
    private Long sellerId;
    private LicenseType licenseType;
    private String licenseNumber;
    private String issuingAuthority;
    private LocalDate validFrom;
    private LocalDate validUntil;
    private String documentFilePath;
    private boolean isVerified;
    private boolean adminReviewed;
    private Instant verifiedAt;
    private Instant createdAt;

    public SellerLicenseResponse() {}

    public static SellerLicenseResponse fromEntity(SellerLicense license) {
        SellerLicenseResponse dto = new SellerLicenseResponse();
        dto.setId(license.getId());
        dto.setApplicationId(license.getApplication() != null ? license.getApplication().getId() : null);
        dto.setSellerId(license.getSeller() != null ? license.getSeller().getId() : null);
        dto.setLicenseType(license.getLicenseType());
        dto.setLicenseNumber(license.getLicenseNumber());
        dto.setIssuingAuthority(license.getIssuingAuthority());
        dto.setValidFrom(license.getValidFrom());
        dto.setValidUntil(license.getValidUntil());
        dto.setDocumentFilePath(license.getDocumentFilePath());
        dto.setVerified(license.isVerified());
        dto.setAdminReviewed(license.isVerified());
        dto.setVerifiedAt(license.getVerifiedAt());
        dto.setCreatedAt(license.getCreatedAt());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public void setSellerId(Long sellerId) {
        this.sellerId = sellerId;
    }

    public LicenseType getLicenseType() {
        return licenseType;
    }

    public void setLicenseType(LicenseType licenseType) {
        this.licenseType = licenseType;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber;
    }

    public String getIssuingAuthority() {
        return issuingAuthority;
    }

    public void setIssuingAuthority(String issuingAuthority) {
        this.issuingAuthority = issuingAuthority;
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }

    public void setValidFrom(LocalDate validFrom) {
        this.validFrom = validFrom;
    }

    public LocalDate getValidUntil() {
        return validUntil;
    }

    public void setValidUntil(LocalDate validUntil) {
        this.validUntil = validUntil;
    }

    public String getDocumentFilePath() {
        return documentFilePath;
    }

    public void setDocumentFilePath(String documentFilePath) {
        this.documentFilePath = documentFilePath;
    }

    public boolean isVerified() {
        return isVerified;
    }

    public void setVerified(boolean verified) {
        isVerified = verified;
        this.adminReviewed = verified;
    }

    /**
     * Indicates whether this statutory retail license document copy has been manually inspected and approved
     * by a platform administrator.
     * Note: This denotes platform administrative review and does not constitute automated external statutory validation.
     */
    public boolean isAdminReviewed() {
        return adminReviewed;
    }

    public void setAdminReviewed(boolean adminReviewed) {
        this.adminReviewed = adminReviewed;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }

    public void setVerifiedAt(Instant verifiedAt) {
        this.verifiedAt = verifiedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
