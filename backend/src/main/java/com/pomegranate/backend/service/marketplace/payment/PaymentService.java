package com.pomegranate.backend.service.marketplace.payment;

import com.pomegranate.backend.dto.marketplace.AdminPaymentSummaryDTO;
import com.pomegranate.backend.dto.marketplace.PaymentAttemptDTO;
import com.pomegranate.backend.dto.marketplace.PaymentInitiateRequest;
import com.pomegranate.backend.dto.marketplace.PaymentInitiateResponse;
import com.pomegranate.backend.dto.marketplace.PaymentVerifyRequest;
import com.pomegranate.backend.dto.marketplace.PaymentVerifyResponse;

import java.util.List;

public interface PaymentService {

    PaymentInitiateResponse initiatePayment(String farmerUsername, PaymentInitiateRequest request);

    PaymentVerifyResponse verifyPayment(String farmerUsername, PaymentVerifyRequest request);

    List<PaymentAttemptDTO> getMyPayments(String farmerUsername);

    PaymentAttemptDTO getPaymentById(Long id, String username);

    PaymentAttemptDTO getPaymentByOrderId(Long orderId, String username);

    AdminPaymentSummaryDTO getAdminPaymentSummary(String search, String status);

    void handleWebhook(String gatewayName, String rawBody, String signatureHeader);

    int processPendingWebhookEvents();
}
