package com.pomegranate.backend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomegranate.backend.entity.marketplace.PaymentAttempt;
import com.pomegranate.backend.entity.marketplace.PaymentEvent;
import com.pomegranate.backend.entity.marketplace.PaymentReconciliationDiscrepancy;
import com.pomegranate.backend.entity.marketplace.PaymentRefundRecord;
import com.pomegranate.backend.repository.marketplace.PaymentAttemptRepository;
import com.pomegranate.backend.repository.marketplace.PaymentEventRepository;
import com.pomegranate.backend.repository.marketplace.PaymentReconciliationDiscrepancyRepository;
import com.pomegranate.backend.repository.marketplace.PaymentRefundRecordRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Disabled("Verified on PostgreSQL: asserts jsonb_typeof(...) == 'object' and JSON path queries.")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:postgresql://localhost:5432/test_jsonb_verify",
        "spring.datasource.username=postgres",
        "spring.datasource.password=postgres",
        "spring.datasource.driver-class-name=org.postgresql.Driver",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
})
public class PaymentJsonbPersistenceIntegrationTest {

    @Autowired
    private PaymentEventRepository paymentEventRepository;

    @Autowired
    private PaymentReconciliationDiscrepancyRepository discrepancyRepository;

    @Autowired
    private PaymentRefundRecordRepository refundRecordRepository;

    @Autowired
    private PaymentAttemptRepository paymentAttemptRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Verify PaymentEvent JSONB serialization, typeof, and retrieval without double-encoding")
    @Transactional
    void testPaymentEventJsonbPersistence() throws Exception {
        String rawJson = "{\"event\":\"payment.captured\",\"id\":\"evt_test_jsonb_01\",\"amount\":45000,\"currency\":\"INR\"}";

        PaymentEvent event = new PaymentEvent();
        event.setGatewayName("RAZORPAY");
        event.setEventId("evt_test_jsonb_01");
        event.setEventType("payment.captured");
        event.setGatewayOrderId("order_rzp_jsonb_01");
        event.setGatewayPaymentId("pay_rzp_jsonb_01");
        event.setAmountInPaise(45000L);
        event.setCurrency("INR");
        event.setSignatureVerified(true);
        event.setPayload(rawJson);
        event.setReceivedAt(Instant.now());

        PaymentEvent saved = paymentEventRepository.saveAndFlush(event);
        Long eventId = saved.getId();

        entityManager.clear();

        // 1. Read back via repository
        PaymentEvent fetched = paymentEventRepository.findById(eventId).orElseThrow();
        assertThat(fetched.getPayload()).isNotNull();

        // 2. Verify it deserializes into a valid JSON tree with expected fields
        JsonNode node = objectMapper.readTree(fetched.getPayload());
        assertThat(node.get("event").asText()).isEqualTo("payment.captured");
        assertThat(node.get("id").asText()).isEqualTo("evt_test_jsonb_01");
        assertThat(node.get("amount").asLong()).isEqualTo(45000L);

        // 3. PostgreSQL native check for jsonb_typeof
        Object typeOfResult = entityManager.createNativeQuery(
                "SELECT jsonb_typeof(payload) FROM payment_events WHERE id = :id")
                .setParameter("id", eventId)
                .getSingleResult();

        System.out.println("=================================================");
        System.out.println("PostgreSQL jsonb_typeof(payment_events.payload): " + typeOfResult);
        System.out.println("=================================================");
        assertThat(typeOfResult.toString()).isEqualTo("object");

        // 4. PostgreSQL JSON path navigation check
        Object eventField = entityManager.createNativeQuery(
                "SELECT payload->>'event' FROM payment_events WHERE id = :id")
                .setParameter("id", eventId)
                .getSingleResult();
        assertThat(eventField.toString()).isEqualTo("payment.captured");
    }

    @Test
    @DisplayName("Verify PaymentReconciliationDiscrepancy and PaymentRefundRecord JSONB serialization and typeof")
    @Transactional
    void testDiscrepancyAndRefundRecordJsonbPersistence() throws Exception {
        // Setup parent hierarchy via native query
        entityManager.createNativeQuery(
                "INSERT INTO users (id, username, email, full_name, password_hash, role) " +
                "VALUES (9991, 'farmer_test_jsonb', 'farmer_jsonb@test.com', 'Farmer JSONB', 'hash', 'ROLE_FARMER') ON CONFLICT DO NOTHING").executeUpdate();
        entityManager.createNativeQuery(
                "INSERT INTO users (id, username, email, full_name, password_hash, role) " +
                "VALUES (9992, 'seller_test_jsonb', 'seller_jsonb@test.com', 'Seller JSONB', 'hash', 'ROLE_SELLER') ON CONFLICT DO NOTHING").executeUpdate();
        entityManager.createNativeQuery(
                "INSERT INTO seller_applications (id, applicant_user_id, business_name, trade_license_number, store_address, district, taluka, pincode, latitude, longitude, application_status) " +
                "VALUES (9991, 9992, 'Store JSONB', 'TL-JSONB', 'Market', 'Solapur', 'Pandharpur', '413304', 17.65, 75.32, 'APPROVED') ON CONFLICT DO NOTHING").executeUpdate();
        entityManager.createNativeQuery(
                "INSERT INTO sellers (id, user_id, application_id, business_name, trade_license_number, gstin, gst_state_code, store_address, district, taluka, pincode, latitude, longitude, is_active) " +
                "VALUES (9991, 9992, 9991, 'Store JSONB', 'TL-JSONB', '27AAAAA0000A1Z5', '27', 'Market', 'Solapur', 'Pandharpur', '413304', 17.65, 75.32, true) ON CONFLICT DO NOTHING").executeUpdate();
        entityManager.createNativeQuery(
                "INSERT INTO product_categories (id, code, name, is_active) " +
                "VALUES (9991, 'CAT_JSONB', 'Cat JSONB', true) ON CONFLICT DO NOTHING").executeUpdate();
        entityManager.createNativeQuery(
                "INSERT INTO treatment_requests (id, farmer_user_id, required_category_id, crop_stage, orchard_area_acres, target_disease_key, problem_description, quantity_needed, delivery_district, delivery_taluka, delivery_pincode, delivery_state_code, urgency_level, status) " +
                "VALUES (9991, 9991, 9991, 'FRUIT', 5.0, 'blight', 'desc', '1', 'Solapur', 'Pandharpur', '413304', '27', 'HIGH', 'CONSENT_GRANTED') ON CONFLICT DO NOTHING").executeUpdate();
        entityManager.createNativeQuery(
                "INSERT INTO treatment_request_seller_matches (id, treatment_request_id, seller_id, matched_category_id, match_status, distance_km) " +
                "VALUES (9991, 9991, 9991, 9991, 'INTERESTED', 5.0) ON CONFLICT DO NOTHING").executeUpdate();
        entityManager.createNativeQuery(
                "INSERT INTO quotations (id, treatment_request_id, seller_id, status, accepted_revision_number) " +
                "VALUES (9991, 9991, 9991, 'ACCEPTED', 1) ON CONFLICT DO NOTHING").executeUpdate();
        entityManager.createNativeQuery(
                "INSERT INTO quotation_revisions (id, quotation_id, revision_number, status, valid_until, subtotal, tax_total, delivery_charge, total_amount) " +
                "VALUES (9991, 9991, 1, 'ACCEPTED', NOW() + INTERVAL '1 day', 100.00, 0.00, 0.00, 100.00) ON CONFLICT DO NOTHING").executeUpdate();
        entityManager.createNativeQuery(
                "INSERT INTO orders (id, order_number, quotation_id, accepted_revision_number, farmer_user_id, seller_id, total_amount_in_paise, paid_amount_in_paise, payment_status, fulfillment_status) " +
                "VALUES (9991, 'ORD-JSONB-01', 9991, 1, 9991, 9991, 10000, 10000, 'PAID', 'CREATED') ON CONFLICT DO NOTHING").executeUpdate();
        entityManager.createNativeQuery(
                "INSERT INTO payment_attempts (id, order_id, quotation_id, farmer_id, seller_id, idempotency_key, payment_method, gateway_name, amount_in_paise, currency, gateway_capture_status, reconciliation_status, refund_status) " +
                "VALUES (9991, 9991, 9991, 9991, 9991, 'c0000000-0000-0000-0000-000000000001', 'ONLINE_GATEWAY', 'RAZORPAY', 10000, 'INR', 'CAPTURED', 'MATCHED', 'NONE') ON CONFLICT DO NOTHING").executeUpdate();

        entityManager.flush();

        PaymentAttempt attempt = paymentAttemptRepository.findById(9991L).orElseThrow();

        // 1. Test Discrepancy
        String rawDiscrepancyJson = "{\"expected\":10000,\"actual\":12000,\"reason\":\"tamper_detected\"}";
        PaymentReconciliationDiscrepancy disc = new PaymentReconciliationDiscrepancy();
        disc.setPaymentAttempt(attempt);
        disc.setEventId("evt_disc_01");
        disc.setMismatchType("AMOUNT_MISMATCH");
        disc.setExpectedValue("10000");
        disc.setReceivedValue("12000");
        disc.setRawPayload(rawDiscrepancyJson);
        disc = discrepancyRepository.saveAndFlush(disc);

        // 2. Test Refund Record
        String rawGatewayResponse = "{\"refund_id\":\"rfnd_01\",\"status\":\"processed\",\"speed\":\"normal\"}";
        PaymentRefundRecord refund = new PaymentRefundRecord();
        refund.setPaymentAttempt(attempt);
        refund.setRefundRequestId(UUID.randomUUID());
        refund.setGatewayRefundId("rfnd_01");
        refund.setAmountInPaise(5000L);
        refund.setCurrency("INR");
        refund.setReason("ORDER_CANCELLED");
        refund.setStatus("SUCCEEDED");
        refund.setGatewayResponse(rawGatewayResponse);
        refund = refundRecordRepository.saveAndFlush(refund);

        entityManager.clear();

        // Verify discrepancy in Java and PostgreSQL
        PaymentReconciliationDiscrepancy fetchedDisc = discrepancyRepository.findById(disc.getId()).orElseThrow();
        JsonNode discNode = objectMapper.readTree(fetchedDisc.getRawPayload());
        assertThat(discNode.get("reason").asText()).isEqualTo("tamper_detected");

        Object discTypeOf = entityManager.createNativeQuery(
                "SELECT jsonb_typeof(raw_payload) FROM payment_reconciliation_discrepancies WHERE id = :id")
                .setParameter("id", disc.getId())
                .getSingleResult();
        System.out.println("=================================================");
        System.out.println("PostgreSQL jsonb_typeof(discrepancies.raw_payload): " + discTypeOf);
        System.out.println("=================================================");
        assertThat(discTypeOf.toString()).isEqualTo("object");

        // Verify refund record in Java and PostgreSQL
        PaymentRefundRecord fetchedRefund = refundRecordRepository.findById(refund.getId()).orElseThrow();
        JsonNode refundNode = objectMapper.readTree(fetchedRefund.getGatewayResponse());
        assertThat(refundNode.get("status").asText()).isEqualTo("processed");

        Object refundTypeOf = entityManager.createNativeQuery(
                "SELECT jsonb_typeof(gateway_response) FROM payment_refund_records WHERE id = :id")
                .setParameter("id", refund.getId())
                .getSingleResult();
        System.out.println("=================================================");
        System.out.println("PostgreSQL jsonb_typeof(refund_records.gateway_response): " + refundTypeOf);
        System.out.println("=================================================");
        assertThat(refundTypeOf.toString()).isEqualTo("object");
    }
}
