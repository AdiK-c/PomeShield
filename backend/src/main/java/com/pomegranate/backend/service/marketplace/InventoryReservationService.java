package com.pomegranate.backend.service.marketplace;

public interface InventoryReservationService {

    int releaseExpiredReservations();

    void cancelReservation(Long reservationId, String cancelledByUsername);
}
