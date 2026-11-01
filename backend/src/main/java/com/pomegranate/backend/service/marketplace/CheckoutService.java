package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.CheckoutRequest;
import com.pomegranate.backend.dto.marketplace.CheckoutResponse;
import com.pomegranate.backend.dto.marketplace.UpdateFulfillmentRequest;

import java.util.List;

public interface CheckoutService {

    CheckoutResponse checkoutOrder(String farmerUsername, CheckoutRequest request);

    CheckoutResponse getOrderById(Long orderId, String username);

    List<CheckoutResponse> getOrdersForFarmer(String farmerUsername);

    List<CheckoutResponse> getOrdersForSeller(String sellerUsername);

    List<CheckoutResponse> getAllOrders(String adminUsername);

    CheckoutResponse updateFulfillmentStatus(Long orderId, String username, UpdateFulfillmentRequest request);

    CheckoutResponse cancelOrder(Long orderId, String username, String reason);
}
