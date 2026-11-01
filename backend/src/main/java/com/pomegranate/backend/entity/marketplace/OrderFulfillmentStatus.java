package com.pomegranate.backend.entity.marketplace;

public enum OrderFulfillmentStatus {
    CREATED,
    CONFIRMED,
    READY_FOR_PICKUP,
    DISPATCHED,
    DELIVERED,
    CANCELLED,
    RETURN_INITIATED,
    RETURNED
}
