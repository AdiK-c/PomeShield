package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.Seller;
import com.pomegranate.backend.entity.marketplace.SellerMatchStatus;
import com.pomegranate.backend.entity.marketplace.TreatmentRequestSellerMatch;
import java.time.Instant;

public class SellerMatchResponse {

    private Long matchId;
    private Long sellerId;
    private String businessName;
    private String storeAddress;
    private String district;
    private String taluka;
    private String pincode;
    private boolean supportsDelivery;
    private Double deliveryRadiusKm;
    private String matchedCategoryName;
    private SellerMatchStatus matchStatus;
    private Double distanceKm;
    private Instant matchedAt;
    private Instant sellerRespondedAt;
    private String sellerResponseNotes;

    public SellerMatchResponse() {}

    public static SellerMatchResponse fromEntity(TreatmentRequestSellerMatch match) {
        if (match == null) return null;
        Seller seller = match.getSeller();
        SellerMatchResponse dto = new SellerMatchResponse();
        dto.setMatchId(match.getId());
        dto.setSellerId(seller.getId());
        dto.setBusinessName(seller.getBusinessName());
        dto.setStoreAddress(seller.getStoreAddress());
        dto.setDistrict(seller.getDistrict());
        dto.setTaluka(seller.getTaluka());
        dto.setPincode(seller.getPincode());
        dto.setSupportsDelivery(seller.isSupportsDelivery());
        dto.setDeliveryRadiusKm(seller.getDeliveryRadiusKm());
        dto.setMatchedCategoryName(match.getMatchedCategory().getName());
        dto.setMatchStatus(match.getMatchStatus());
        dto.setDistanceKm(match.getDistanceKm());
        dto.setMatchedAt(match.getMatchedAt());
        dto.setSellerRespondedAt(match.getSellerRespondedAt());
        dto.setSellerResponseNotes(match.getSellerResponseNotes());
        return dto;
    }

    public Long getMatchId() {
        return matchId;
    }

    public void setMatchId(Long matchId) {
        this.matchId = matchId;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public void setSellerId(Long sellerId) {
        this.sellerId = sellerId;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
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

    public String getMatchedCategoryName() {
        return matchedCategoryName;
    }

    public void setMatchedCategoryName(String matchedCategoryName) {
        this.matchedCategoryName = matchedCategoryName;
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

    public Instant getMatchedAt() {
        return matchedAt;
    }

    public void setMatchedAt(Instant matchedAt) {
        this.matchedAt = matchedAt;
    }

    public Instant getSellerRespondedAt() {
        return sellerRespondedAt;
    }

    public void setSellerRespondedAt(Instant sellerRespondedAt) {
        this.sellerRespondedAt = sellerRespondedAt;
    }

    public String getSellerResponseNotes() {
        return sellerResponseNotes;
    }

    public void setSellerResponseNotes(String sellerResponseNotes) {
        this.sellerResponseNotes = sellerResponseNotes;
    }
}
