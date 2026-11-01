package com.pomegranate.backend.service.marketplace.payment;

import com.pomegranate.backend.entity.marketplace.PaymentAttempt;
import com.pomegranate.backend.entity.marketplace.PaymentRefundRecord;

public interface PaymentGatewayProvider {

    String getGatewayName();

    String getKeyId();

    PaymentOrderResult createPaymentOrder(PaymentAttempt attempt);

    boolean verifySignature(String rawBody, String signatureHeader, String webhookSecret);

    boolean verifyPaymentSignature(String gatewayOrderId, String gatewayPaymentId, String signature);

    PaymentDetailsResult fetchPayment(String paymentId);

    RefundResult initiateRefund(PaymentAttempt attempt, PaymentRefundRecord refundRecord);
}
