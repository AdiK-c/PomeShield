package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.Seller;

import java.time.Instant;

public class SellerProfileResponse {

    private Long id;
    private Long userId;
    private String username;
    private String ownerName;
    private String email;
    private String businessName;
    private String tradeLicenseNumber;
    private String gstin;
    private String storeAddress;
    private String district;
    private String taluka;
    private String pincode;
    private Double latitude;
    private Double longitude;
    private boolean isActive;
    private boolean supportsDelivery;
    private Double deliveryRadiusKm;
    private Instant verifiedAt;
    private Instant createdAt;

    public SellerProfileResponse() {}

    public static SellerProfileResponse fromEntity(Seller seller) {
        SellerProfileResponse dto = new SellerProfileResponse();
        dto.setId(seller.getId());
        if (seller.getUser() != null) {
            dto.setUserId(seller.getUser().getId());
            dto.setUsername(seller.getUser().getUsername());
            dto.setOwnerName(seller.getUser().getFullName());
            dto.setEmail(seller.getUser().getEmail());
        }
        dto.setBusinessName(seller.getBusinessName());
        dto.setTradeLicenseNumber(seller.getTradeLicenseNumber());
        dto.setGstin(seller.getGstin());
        dto.setStoreAddress(seller.getStoreAddress());
        dto.setDistrict(seller.getDistrict());
        dto.setTaluka(seller.getTaluka());
        dto.setPincode(seller.getPincode());
        dto.setLatitude(seller.getLatitude());
        dto.setLongitude(seller.getLongitude());
        dto.setActive(seller.isActive());
        dto.setSupportsDelivery(seller.isSupportsDelivery());
        dto.setDeliveryRadiusKm(seller.getDeliveryRadiusKm());
        dto.setVerifiedAt(seller.getVerifiedAt());
        dto.setCreatedAt(seller.getCreatedAt());
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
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

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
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
