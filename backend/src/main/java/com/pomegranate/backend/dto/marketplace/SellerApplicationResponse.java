package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.ApplicationStatus;
import com.pomegranate.backend.entity.marketplace.SellerApplication;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

public class SellerApplicationResponse {

    private Long id;
    private Long applicantUserId;
    private String applicantUsername;
    private String applicantFullName;
    private String applicantEmail;
    private String businessName;
    private String tradeLicenseNumber;
    private String gstin;
    private String storeAddress;
    private String district;
    private String taluka;
    private String pincode;
    private Double latitude;
    private Double longitude;
    private boolean supportsDelivery;
    private Double deliveryRadiusKm;
    private ApplicationStatus applicationStatus;
    private Long reviewedByAdminId;
    private String adminReviewNotes;
    private Instant reviewedAt;
    private List<SellerLicenseResponse> licenses;
    private Instant createdAt;
    private Instant updatedAt;

    public SellerApplicationResponse() {}

    public static SellerApplicationResponse fromEntity(SellerApplication app) {
        SellerApplicationResponse dto = new SellerApplicationResponse();
        dto.setId(app.getId());
        if (app.getApplicant() != null) {
            dto.setApplicantUserId(app.getApplicant().getId());
            dto.setApplicantUsername(app.getApplicant().getUsername());
            dto.setApplicantFullName(app.getApplicant().getFullName());
            dto.setApplicantEmail(app.getApplicant().getEmail());
        }
        dto.setBusinessName(app.getBusinessName());
        dto.setTradeLicenseNumber(app.getTradeLicenseNumber());
        dto.setGstin(app.getGstin());
        dto.setStoreAddress(app.getStoreAddress());
        dto.setDistrict(app.getDistrict());
        dto.setTaluka(app.getTaluka());
        dto.setPincode(app.getPincode());
        dto.setLatitude(app.getLatitude());
        dto.setLongitude(app.getLongitude());
        dto.setSupportsDelivery(app.isSupportsDelivery());
        dto.setDeliveryRadiusKm(app.getDeliveryRadiusKm());
        dto.setApplicationStatus(app.getApplicationStatus());
        if (app.getReviewedByAdmin() != null) {
            dto.setReviewedByAdminId(app.getReviewedByAdmin().getId());
        }
        dto.setAdminReviewNotes(app.getAdminReviewNotes());
        dto.setReviewedAt(app.getReviewedAt());
        if (app.getLicenses() != null) {
            dto.setLicenses(app.getLicenses().stream()
                    .map(SellerLicenseResponse::fromEntity)
                    .collect(Collectors.toList()));
        }
        dto.setCreatedAt(app.getCreatedAt());
        dto.setUpdatedAt(app.getUpdatedAt());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getApplicantUserId() {
        return applicantUserId;
    }

    public void setApplicantUserId(Long applicantUserId) {
        this.applicantUserId = applicantUserId;
    }

    public String getApplicantUsername() {
        return applicantUsername;
    }

    public void setApplicantUsername(String applicantUsername) {
        this.applicantUsername = applicantUsername;
    }

    public String getApplicantFullName() {
        return applicantFullName;
    }

    public void setApplicantFullName(String applicantFullName) {
        this.applicantFullName = applicantFullName;
    }

    public String getApplicantEmail() {
        return applicantEmail;
    }

    public void setApplicantEmail(String applicantEmail) {
        this.applicantEmail = applicantEmail;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public String getTradeLicenseNumber() {
        return tradeLicenseNumber;
    }

    public void setTradeLicenseNumber(String tradeLicenseNumber) {
        this.tradeLicenseNumber = tradeLicenseNumber;
    }

    public String getGstin() {
        return gstin;
    }

    public void setGstin(String gstin) {
        this.gstin = gstin;
    }

    public String getStoreAddress() {
        return storeAddress;
    }

    public void setStoreAddress(String storeAddress) {
        this.storeAddress = storeAddress;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getTaluka() {
        return taluka;
    }

    public void setTaluka(String taluka) {
        this.taluka = taluka;
    }

    public String getPincode() {
        return pincode;
    }

    public void setPincode(String pincode) {
        this.pincode = pincode;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public boolean isSupportsDelivery() {
        return supportsDelivery;
    }

    public void setSupportsDelivery(boolean supportsDelivery) {
        this.supportsDelivery = supportsDelivery;
    }

    public Double getDeliveryRadiusKm() {
        return deliveryRadiusKm;
    }

    public void setDeliveryRadiusKm(Double deliveryRadiusKm) {
        this.deliveryRadiusKm = deliveryRadiusKm;
    }

    public ApplicationStatus getApplicationStatus() {
        return applicationStatus;
    }

    public void setApplicationStatus(ApplicationStatus applicationStatus) {
        this.applicationStatus = applicationStatus;
    }

    public Long getReviewedByAdminId() {
        return reviewedByAdminId;
    }

    public void setReviewedByAdminId(Long reviewedByAdminId) {
        this.reviewedByAdminId = reviewedByAdminId;
    }

    public String getAdminReviewNotes() {
        return adminReviewNotes;
    }

    public void setAdminReviewNotes(String adminReviewNotes) {
        this.adminReviewNotes = adminReviewNotes;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(Instant reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public List<SellerLicenseResponse> getLicenses() {
        return licenses;
    }

    public void setLicenses(List<SellerLicenseResponse> licenses) {
        this.licenses = licenses;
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
