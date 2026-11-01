package com.pomegranate.backend.entity.marketplace;

public enum OrderPaymentStatus {
    PENDING,
    PAID,
    OFFLINE_SETTLEMENT_CONFIRMED,
    PARTIALLY_REFUNDED,
    REFUNDED,
    FAILED
}
