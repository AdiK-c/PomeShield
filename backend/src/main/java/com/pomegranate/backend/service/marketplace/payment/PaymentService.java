package com.pomegranate.backend.service.marketplace.payment;

import com.pomegranate.backend.dto.marketplace.PaymentInitiateRequest;
import com.pomegranate.backend.dto.marketplace.PaymentInitiateResponse;

public interface PaymentService {

    PaymentInitiateResponse initiatePayment(String farmerUsername, PaymentInitiateRequest request);

    void handleWebhook(String gatewayName, String rawBody, String signatureHeader);

    int processPendingWebhookEvents();
}
