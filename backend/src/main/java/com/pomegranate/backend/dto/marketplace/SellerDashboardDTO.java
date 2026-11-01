package com.pomegranate.backend.dto.marketplace;

import java.util.ArrayList;
import java.util.List;

public class SellerDashboardDTO {

    private Long sellerId;
    private String businessName;
    private long totalProducts;
    private long activeProducts;
    private long outOfStockProducts;
    private long totalOrders;
    private long pendingOrders;
    private long dispatchedOrders;
    private long completedOrders;
    private long cancelledOrders;
    private long totalRevenueInPaise;
    private List<CheckoutResponse> recentOrders = new ArrayList<>();

    public SellerDashboardDTO() {}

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

    public long getTotalProducts() {
        return totalProducts;
    }

    public void setTotalProducts(long totalProducts) {
        this.totalProducts = totalProducts;
    }

    public long getActiveProducts() {
        return activeProducts;
    }

    public void setActiveProducts(long activeProducts) {
        this.activeProducts = activeProducts;
    }

    public long getOutOfStockProducts() {
        return outOfStockProducts;
    }

    public void setOutOfStockProducts(long outOfStockProducts) {
        this.outOfStockProducts = outOfStockProducts;
    }

    public long getTotalOrders() {
        return totalOrders;
    }

    public void setTotalOrders(long totalOrders) {
        this.totalOrders = totalOrders;
    }

    public long getPendingOrders() {
        return pendingOrders;
    }

    public void setPendingOrders(long pendingOrders) {
        this.pendingOrders = pendingOrders;
    }

    public long getDispatchedOrders() {
        return dispatchedOrders;
    }

    public void setDispatchedOrders(long dispatchedOrders) {
        this.dispatchedOrders = dispatchedOrders;
    }

    public long getCompletedOrders() {
        return completedOrders;
    }

    public void setCompletedOrders(long completedOrders) {
        this.completedOrders = completedOrders;
    }

    public long getCancelledOrders() {
        return cancelledOrders;
    }

    public void setCancelledOrders(long cancelledOrders) {
        this.cancelledOrders = cancelledOrders;
    }

    public long getTotalRevenueInPaise() {
        return totalRevenueInPaise;
    }

    public void setTotalRevenueInPaise(long totalRevenueInPaise) {
        this.totalRevenueInPaise = totalRevenueInPaise;
    }

    public List<CheckoutResponse> getRecentOrders() {
        return recentOrders;
    }

    public void setRecentOrders(List<CheckoutResponse> recentOrders) {
        this.recentOrders = recentOrders;
    }
}
