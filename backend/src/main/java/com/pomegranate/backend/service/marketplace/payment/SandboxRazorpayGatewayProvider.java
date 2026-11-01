package com.pomegranate.backend.service.marketplace.payment;

import com.pomegranate.backend.entity.marketplace.PaymentAttempt;
import com.pomegranate.backend.entity.marketplace.PaymentRefundRecord;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.UUID;

@Component
public class SandboxRazorpayGatewayProvider implements PaymentGatewayProvider {

    private static final Logger log = LoggerFactory.getLogger(SandboxRazorpayGatewayProvider.class);
    private static final String HMAC_SHA256 = "HmacSHA256";

    private final Environment environment;

    @Value("${marketplace.payment.mode:sandbox}")
    private String paymentMode;

    @Value("${marketplace.payment.razorpay.key-id:}")
    private String keyId;

    @Value("${marketplace.payment.razorpay.key-secret:}")
    private String keySecret;

    @Value("${marketplace.payment.razorpay.webhook-secret:}")
    private String webhookSecret;

    public SandboxRazorpayGatewayProvider(Environment environment) {
        this.environment = environment;
    }

    @PostConstruct
    public void validateCredentialsIsolation() {
        boolean isProduction = "production".equalsIgnoreCase(paymentMode)
                || Arrays.asList(environment.getActiveProfiles()).contains("prod")
                || Arrays.asList(environment.getActiveProfiles()).contains("production");

        if (isProduction) {
            if (keyId == null || keyId.isBlank() || keyId.startsWith("rzp_test_") || "rzp_test_pomegranate_2026".equals(keyId)) {
                throw new IllegalStateException("FATAL CONFIGURATION ERROR: Production payment mode is active, but a valid production marketplace.payment.razorpay.key-id is not configured. Sandbox test keys are strictly prohibited in production.");
            }
            if (keySecret == null || keySecret.isBlank() || keySecret.startsWith("secret_test_") || "secret_test_pomegranate_2026".equals(keySecret)) {
                throw new IllegalStateException("FATAL CONFIGURATION ERROR: Production payment mode is active, but a valid production marketplace.payment.razorpay.key-secret is not configured. Sandbox test secrets are strictly prohibited in production.");
            }
            if (webhookSecret == null || webhookSecret.isBlank()) {
                throw new IllegalStateException("FATAL CONFIGURATION ERROR: Production payment mode is active, but marketplace.payment.razorpay.webhook-secret is not configured. Mandatory signature verification requires an authorized webhook secret.");
            }
            log.info("PaymentGatewayProvider initialized in PRODUCTION mode with validated credentials.");
        } else {
            // Explicitly isolated sandbox defaults for local dev / automated integration tests
            if (keyId == null || keyId.isBlank()) {
                this.keyId = "rzp_test_pomegranate_2026";
            }
            if (keySecret == null || keySecret.isBlank()) {
                this.keySecret = "secret_test_pomegranate_2026";
            }
            if (webhookSecret == null || webhookSecret.isBlank()) {
                this.webhookSecret = "secret_test_pomegranate_2026";
            }
            log.warn("PaymentGatewayProvider operating in ISOLATED SANDBOX mode with local mock test credentials. (Strictly prohibited in production)");
        }
    }

    @Override
    public String getGatewayName() {
        return "RAZORPAY";
    }

    @Override
    public String getKeyId() {
        return this.keyId;
    }

    @Override
    public PaymentOrderResult createPaymentOrder(PaymentAttempt attempt) {
        String gatewayOrderId = "order_rzp_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        log.info("Sandbox Razorpay order created: {} for attempt {}", gatewayOrderId, attempt.getId());
        // Only return the public key identifier; secret is strictly never exposed
        return new PaymentOrderResult(gatewayOrderId, attempt.getAmountInPaise(), attempt.getCurrency(), keyId);
    }

    @Override
    public boolean verifySignature(String rawBody, String signatureHeader, String incomingSecret) {
        if (rawBody == null || signatureHeader == null || signatureHeader.isBlank()) {
            log.warn("Webhook signature validation rejected: missing payload body or signature header.");
            return false;
        }
        String secretToUse = (incomingSecret != null && !incomingSecret.isBlank()) ? incomingSecret : this.webhookSecret;
        if (secretToUse == null || secretToUse.isBlank()) {
            log.error("Webhook signature validation failed: no webhook secret is configured.");
            return false;
        }
        try {
            Mac sha256Hmac = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec secretKey = new SecretKeySpec(secretToUse.getBytes(StandardCharsets.UTF_8), HMAC_SHA256);
            sha256Hmac.init(secretKey);
            byte[] hashBytes = sha256Hmac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8));
            String expectedSignature = HexFormat.of().formatHex(hashBytes);

            return MessageDigest.isEqual(
                    expectedSignature.getBytes(StandardCharsets.UTF_8),
                    signatureHeader.trim().getBytes(StandardCharsets.UTF_8)
            );
        } catch (Exception e) {
            log.error("Failed to verify HMAC signature: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public boolean verifyPaymentSignature(String gatewayOrderId, String gatewayPaymentId, String signature) {
        if (gatewayOrderId == null || gatewayPaymentId == null || signature == null || signature.isBlank()) {
            log.warn("Payment signature validation rejected: missing order_id, payment_id, or signature.");
            return false;
        }
        if (keySecret == null || keySecret.isBlank()) {
            log.error("Payment signature validation failed: no key secret is configured.");
            return false;
        }
        try {
            String payload = gatewayOrderId + "|" + gatewayPaymentId;
            Mac sha256Hmac = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec secretKey = new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256);
            sha256Hmac.init(secretKey);
            byte[] hashBytes = sha256Hmac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            String expectedSignature = HexFormat.of().formatHex(hashBytes);

            return MessageDigest.isEqual(
                    expectedSignature.getBytes(StandardCharsets.UTF_8),
                    signature.trim().getBytes(StandardCharsets.UTF_8)
            );
        } catch (Exception e) {
            log.error("Failed to verify payment HMAC signature: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public PaymentDetailsResult fetchPayment(String paymentId) {
        return new PaymentDetailsResult(paymentId, "order_rzp_mock", "captured", 10000L, "INR");
    }

    @Override
    public RefundResult initiateRefund(PaymentAttempt attempt, PaymentRefundRecord refundRecord) {
        String gatewayRefundId = "rfnd_rzp_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        log.info("Sandbox Razorpay refund initiated: {} for amount {}", gatewayRefundId, refundRecord.getAmountInPaise());
        return new RefundResult(true, gatewayRefundId, "processed", null);
    }
}
