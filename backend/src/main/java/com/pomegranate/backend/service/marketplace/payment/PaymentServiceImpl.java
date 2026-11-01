package com.pomegranate.backend.service.marketplace.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomegranate.backend.dto.marketplace.*;
import com.pomegranate.backend.entity.User;
import com.pomegranate.backend.entity.marketplace.*;
import com.pomegranate.backend.exception.BadRequestException;
import com.pomegranate.backend.exception.ForbiddenException;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.repository.marketplace.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PaymentServiceImpl implements PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentServiceImpl.class);

    private final OrderRepository orderRepository;
    private final QuotationRepository quotationRepository;
    private final PaymentAttemptRepository paymentAttemptRepository;
    private final PaymentEventRepository paymentEventRepository;
    private final PaymentEventProcessingRepository eventProcessingRepository;
    private final PaymentReconciliationDiscrepancyRepository discrepancyRepository;
    private final UserRepository userRepository;
    private final PaymentGatewayProvider gatewayProvider;
    private final ObjectMapper objectMapper;
    private final com.pomegranate.backend.service.marketplace.NotificationService notificationService;

    public PaymentServiceImpl(
            OrderRepository orderRepository,
            QuotationRepository quotationRepository,
            PaymentAttemptRepository paymentAttemptRepository,
            PaymentEventRepository paymentEventRepository,
            PaymentEventProcessingRepository eventProcessingRepository,
            PaymentReconciliationDiscrepancyRepository discrepancyRepository,
            UserRepository userRepository,
            PaymentGatewayProvider gatewayProvider,
            ObjectMapper objectMapper,
            com.pomegranate.backend.service.marketplace.NotificationService notificationService) {
        this.orderRepository = orderRepository;
        this.quotationRepository = quotationRepository;
        this.paymentAttemptRepository = paymentAttemptRepository;
        this.paymentEventRepository = paymentEventRepository;
        this.eventProcessingRepository = eventProcessingRepository;
        this.discrepancyRepository = discrepancyRepository;
        this.userRepository = userRepository;
        this.gatewayProvider = gatewayProvider;
        this.objectMapper = objectMapper;
        this.notificationService = notificationService;
    }

    private User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    @Override
    @Transactional
    public PaymentInitiateResponse initiatePayment(String farmerUsername, PaymentInitiateRequest request) {
        String pm = request.getPaymentMethod() != null ? request.getPaymentMethod().trim().toUpperCase() : "ONLINE_GATEWAY";
        if (!List.of("ONLINE_GATEWAY", "ONLINE_UPI", "ONLINE_CARD", "ONLINE_NETBANKING").contains(pm)) {
            throw new BadRequestException("Invalid payment method: '" + request.getPaymentMethod() +
                "'. payment_attempts only accepts online gateway methods (ONLINE_GATEWAY, ONLINE_UPI, ONLINE_CARD, ONLINE_NETBANKING). " +
                "Offline settlement must be recorded via seller settlement receipts.");
        }

        User farmer = getUserByUsername(farmerUsername);

        // Tier 3: Lock Order FOR UPDATE
        Order order = orderRepository.findByIdForUpdate(request.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + request.getOrderId()));

        if (!order.getFarmerUser().getId().equals(farmer.getId())) {
            throw new ForbiddenException("Order does not belong to authenticated farmer");
        }

        if (order.getPaymentStatus() == OrderPaymentStatus.PAID ||
            order.getPaymentStatus() == OrderPaymentStatus.OFFLINE_SETTLEMENT_CONFIRMED) {
            throw new BadRequestException("Order is already paid in full");
        }

        Quotation quotation = quotationRepository.findById(order.getQuotationId())
                .orElseThrow(() -> new ResourceNotFoundException("Quotation not found: " + order.getQuotationId()));

        // Tier 4: Insert PaymentAttempt
        PaymentAttempt attempt = new PaymentAttempt();
        attempt.setOrder(order);
        attempt.setQuotation(quotation);
        attempt.setFarmer(farmer);
        attempt.setSeller(order.getSeller());
        attempt.setIdempotencyKey(UUID.randomUUID());
        attempt.setGatewayName(request.getGatewayName() != null ? request.getGatewayName() : "RAZORPAY");
        attempt.setPaymentMethod(pm);
        attempt.setAmountInPaise(order.getTotalAmountInPaise());
        attempt.setCurrency(order.getCurrency());
        attempt.setGatewayCaptureStatus("PENDING");
        attempt.setReconciliationStatus("MATCHED");
        attempt.setRefundStatus("NONE");

        PaymentOrderResult orderResult = gatewayProvider.createPaymentOrder(attempt);
        attempt.setGatewayOrderId(orderResult.getGatewayOrderId());
        attempt = paymentAttemptRepository.save(attempt);

        log.info("Payment attempt created: {} (Gateway Order: {}) for order {}",
                attempt.getId(), attempt.getGatewayOrderId(), order.getOrderNumber());

        notificationService.sendNotification(
                farmer,
                "PAYMENT_INITIATED",
                "Payment Initiated",
                "Payment of ₹" + (attempt.getAmountInPaise() / 100.0) + " initiated for order " + order.getOrderNumber(),
                "ORDER",
                order.getId()
        );

        PaymentInitiateResponse response = new PaymentInitiateResponse();
        response.setPaymentAttemptId(attempt.getId());
        response.setOrderId(order.getId());
        response.setOrderNumber(order.getOrderNumber());
        response.setGatewayName(attempt.getGatewayName());
        response.setGatewayOrderId(attempt.getGatewayOrderId());
        response.setAmountInPaise(attempt.getAmountInPaise());
        response.setCurrency(attempt.getCurrency());
        response.setKeyId(orderResult.getKeyId());
        return response;
    }

    @Override
    @Transactional
    public PaymentVerifyResponse verifyPayment(String farmerUsername, PaymentVerifyRequest request) {
        User farmer = getUserByUsername(farmerUsername);

        PaymentAttempt attempt = paymentAttemptRepository.findById(request.getPaymentAttemptId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment attempt not found: " + request.getPaymentAttemptId()));

        boolean isFarmer = attempt.getFarmer().getId().equals(farmer.getId());
        boolean isAdmin = farmer.getRole() == com.pomegranate.backend.entity.Role.ROLE_ADMIN;
        if (!isFarmer && !isAdmin) {
            throw new ForbiddenException("Payment attempt does not belong to authenticated user");
        }

        // Lock Order and PaymentAttempt FOR UPDATE
        Order order = orderRepository.findByIdForUpdate(attempt.getOrder().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + attempt.getOrder().getId()));
        PaymentAttempt lockedAttempt = paymentAttemptRepository.findByIdForUpdate(attempt.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment attempt not found"));

        // Idempotency: if already CAPTURED and PAID, return success
        if ("CAPTURED".equalsIgnoreCase(lockedAttempt.getGatewayCaptureStatus()) &&
            order.getPaymentStatus() == OrderPaymentStatus.PAID) {
            PaymentVerifyResponse response = new PaymentVerifyResponse();
            response.setSuccess(true);
            response.setPaymentAttemptId(lockedAttempt.getId());
            response.setOrderId(order.getId());
            response.setOrderNumber(order.getOrderNumber());
            response.setPaymentStatus("PAID");
            response.setGatewayPaymentId(lockedAttempt.getGatewayPaymentId());
            response.setAmountInPaise(lockedAttempt.getAmountInPaise());
            response.setCurrency(lockedAttempt.getCurrency());
            response.setMessage("Payment already verified and confirmed");
            return response;
        }

        // Verify Razorpay callback signature
        boolean isValid = gatewayProvider.verifyPaymentSignature(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature()
        );

        if (!isValid) {
            lockedAttempt.setFailureReason("Invalid signature verification failed");
            lockedAttempt.setGatewayCaptureStatus("FAILED");
            paymentAttemptRepository.save(lockedAttempt);
            throw new BadRequestException("Invalid payment signature verification failed");
        }

        // Signature is valid: persist verification
        lockedAttempt.setSignatureVerified(true);
        lockedAttempt.setGatewaySignature(request.getRazorpaySignature());
        lockedAttempt.setGatewayPaymentId(request.getRazorpayPaymentId());
        lockedAttempt.setGatewayCaptureStatus("CAPTURED");
        lockedAttempt.setVerifiedAt(Instant.now());
        lockedAttempt.setReconciledAt(Instant.now());
        lockedAttempt.setFailureReason(null);
        paymentAttemptRepository.save(lockedAttempt);

        order.setPaidAmountInPaise(order.getTotalAmountInPaise());
        order.setPaymentStatus(OrderPaymentStatus.PAID);
        orderRepository.save(order);

        notificationService.sendNotification(
                order.getFarmerUser(),
                "PAYMENT_SUCCESSFUL",
                "Payment Successful",
                "Payment of ₹" + (order.getPaidAmountInPaise() / 100.0) + " received for order " + order.getOrderNumber(),
                "ORDER",
                order.getId()
        );
        notificationService.sendNotification(
                order.getSeller().getUser(),
                "PAYMENT_SUCCESSFUL",
                "Payment Received",
                "Customer completed online payment for order " + order.getOrderNumber(),
                "ORDER",
                order.getId()
        );

        PaymentVerifyResponse response = new PaymentVerifyResponse();
        response.setSuccess(true);
        response.setPaymentAttemptId(lockedAttempt.getId());
        response.setOrderId(order.getId());
        response.setOrderNumber(order.getOrderNumber());
        response.setPaymentStatus("PAID");
        response.setGatewayPaymentId(lockedAttempt.getGatewayPaymentId());
        response.setAmountInPaise(lockedAttempt.getAmountInPaise());
        response.setCurrency(lockedAttempt.getCurrency());
        response.setMessage("Payment verified and confirmed successfully");
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentAttemptDTO> getMyPayments(String farmerUsername) {
        User farmer = getUserByUsername(farmerUsername);
        List<PaymentAttempt> attempts = paymentAttemptRepository.findByFarmerIdOrderByCreatedAtDesc(farmer.getId());
        return attempts.stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentAttemptDTO getPaymentById(Long id, String username) {
        User user = getUserByUsername(username);
        PaymentAttempt attempt = paymentAttemptRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment attempt not found: " + id));

        boolean isFarmer = attempt.getFarmer().getId().equals(user.getId());
        boolean isSeller = attempt.getSeller().getUser().getId().equals(user.getId());
        boolean isAdmin = user.getRole() == com.pomegranate.backend.entity.Role.ROLE_ADMIN;
        if (!isFarmer && !isSeller && !isAdmin) {
            throw new ForbiddenException("Not authorized to view this payment attempt");
        }

        return mapToDTO(attempt);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentAttemptDTO getPaymentByOrderId(Long orderId, String username) {
        User user = getUserByUsername(username);
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        boolean isFarmer = order.getFarmerUser().getId().equals(user.getId());
        boolean isSeller = order.getSeller().getUser().getId().equals(user.getId());
        boolean isAdmin = user.getRole() == com.pomegranate.backend.entity.Role.ROLE_ADMIN;
        if (!isFarmer && !isSeller && !isAdmin) {
            throw new ForbiddenException("Not authorized to view payment for this order");
        }

        PaymentAttempt attempt = paymentAttemptRepository.findTopByOrderIdOrderByCreatedAtDesc(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("No payment attempts found for order: " + orderId));

        return mapToDTO(attempt);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminPaymentSummaryDTO getAdminPaymentSummary(String search, String status) {
        List<PaymentAttempt> all = paymentAttemptRepository.findAllByOrderByCreatedAtDesc();

        long totalCapturedPaise = 0L;
        long pendingPaise = 0L;
        long failedCount = 0L;
        long successfulCount = 0L;
        long refundedPaise = 0L;

        for (PaymentAttempt pa : all) {
            String capture = pa.getGatewayCaptureStatus();
            if ("CAPTURED".equalsIgnoreCase(capture)) {
                totalCapturedPaise += pa.getAmountInPaise();
                successfulCount++;
            } else if ("PENDING".equalsIgnoreCase(capture)) {
                pendingPaise += pa.getAmountInPaise();
            } else if ("FAILED".equalsIgnoreCase(capture)) {
                failedCount++;
            }

            if ("REFUNDED".equalsIgnoreCase(pa.getRefundStatus()) || "PARTIALLY_REFUNDED".equalsIgnoreCase(pa.getRefundStatus())) {
                refundedPaise += pa.getAmountInPaise();
            }
        }

        List<PaymentAttempt> filtered = all.stream().filter(pa -> {
            if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
                if (!status.equalsIgnoreCase(pa.getGatewayCaptureStatus())) {
                    return false;
                }
            }
            if (search != null && !search.isBlank()) {
                String term = search.toLowerCase();
                boolean matchesOrder = pa.getOrder() != null && pa.getOrder().getOrderNumber().toLowerCase().contains(term);
                boolean matchesPaymentId = pa.getGatewayPaymentId() != null && pa.getGatewayPaymentId().toLowerCase().contains(term);
                boolean matchesOrderId = pa.getGatewayOrderId() != null && pa.getGatewayOrderId().toLowerCase().contains(term);
                return matchesOrder || matchesPaymentId || matchesOrderId;
            }
            return true;
        }).collect(Collectors.toList());

        AdminPaymentSummaryDTO summary = new AdminPaymentSummaryDTO();
        summary.setTotalCapturedAmountInPaise(totalCapturedPaise);
        summary.setPendingPaymentAmountInPaise(pendingPaise);
        summary.setFailedPaymentCount(failedCount);
        summary.setSuccessfulPaymentCount(successfulCount);
        summary.setRefundedAmountInPaise(refundedPaise);
        summary.setPayments(filtered.stream().map(this::mapToDTO).collect(Collectors.toList()));
        return summary;
    }

    private PaymentAttemptDTO mapToDTO(PaymentAttempt pa) {
        PaymentAttemptDTO dto = new PaymentAttemptDTO();
        dto.setId(pa.getId());
        if (pa.getOrder() != null) {
            dto.setOrderId(pa.getOrder().getId());
            dto.setOrderNumber(pa.getOrder().getOrderNumber());
        }
        dto.setAmountInPaise(pa.getAmountInPaise());
        dto.setCurrency(pa.getCurrency());
        dto.setPaymentMethod(pa.getPaymentMethod());
        dto.setGatewayName(pa.getGatewayName());
        dto.setGatewayOrderId(pa.getGatewayOrderId());
        dto.setGatewayPaymentId(pa.getGatewayPaymentId());
        dto.setGatewayCaptureStatus(pa.getGatewayCaptureStatus());
        dto.setRefundStatus(pa.getRefundStatus());
        dto.setSignatureVerified(pa.isSignatureVerified());
        dto.setFailureReason(pa.getFailureReason());
        dto.setCreatedAt(pa.getCreatedAt());
        dto.setVerifiedAt(pa.getVerifiedAt());
        return dto;
    }

    @Override
    @Transactional
    public void handleWebhook(String gatewayName, String rawBody, String signatureHeader) {
        if (!gatewayProvider.verifySignature(rawBody, signatureHeader, null)) {
            log.warn("Invalid webhook signature received from gateway: {}", gatewayName);
            throw new BadRequestException("Invalid webhook signature");
        }

        JsonNode root;
        try {
            root = objectMapper.readTree(rawBody);
        } catch (Exception e) {
            throw new BadRequestException("Malformed webhook JSON payload");
        }

        String eventId = root.has("id") ? root.get("id").asText() : UUID.randomUUID().toString();
        String eventType = root.has("event") ? root.get("event").asText() : "payment.captured";

        // Idempotency check: if event already ingested, do not duplicate
        if (paymentEventRepository.findByGatewayNameAndEventId(gatewayName, eventId).isPresent()) {
            log.info("Duplicate webhook event {} already ingested; skipping.", eventId);
            return;
        }

        JsonNode payloadNode = root.has("payload") ? root.get("payload") : root;
        JsonNode paymentNode = payloadNode.has("payment") ? payloadNode.get("payment").get("entity") : payloadNode;

        String gatewayPaymentId = paymentNode.has("id") ? paymentNode.get("id").asText() : null;
        String gatewayOrderId = paymentNode.has("order_id") ? paymentNode.get("order_id").asText() : null;
        long amountInPaise = paymentNode.has("amount") ? paymentNode.get("amount").asLong() : 0L;
        String currency = paymentNode.has("currency") ? paymentNode.get("currency").asText() : "INR";

        PaymentEvent event = new PaymentEvent();
        event.setGatewayName(gatewayName);
        event.setEventId(eventId);
        event.setEventType(eventType);
        event.setGatewayOrderId(gatewayOrderId);
        event.setGatewayPaymentId(gatewayPaymentId);
        event.setAmountInPaise(amountInPaise);
        event.setCurrency(currency);
        event.setSignatureVerified(true);
        event.setPayload(rawBody);
        event = paymentEventRepository.save(event);

        PaymentEventProcessing processing = new PaymentEventProcessing();
        processing.setPaymentEvent(event);
        processing.setStatus("READY");
        eventProcessingRepository.save(processing);

        // Process immediately within pipeline
        processEventRecord(event, processing);
    }

    private void processEventRecord(PaymentEvent event, PaymentEventProcessing processing) {
        processing.setStatus("PROCESSING");
        processing.setStartedAt(Instant.now());

        if (event.getGatewayOrderId() == null && event.getGatewayPaymentId() == null) {
            processing.setStatus("FAILED_TERMINAL");
            processing.setLastErrorMessage("Missing order_id and payment_id in event payload");
            eventProcessingRepository.save(processing);
            return;
        }

        PaymentAttempt attempt = null;
        if (event.getGatewayOrderId() != null) {
            attempt = paymentAttemptRepository.findByGatewayNameAndGatewayOrderId(event.getGatewayName(), event.getGatewayOrderId()).orElse(null);
        }
        if (attempt == null && event.getGatewayPaymentId() != null) {
            attempt = paymentAttemptRepository.findByGatewayNameAndGatewayPaymentId(event.getGatewayName(), event.getGatewayPaymentId()).orElse(null);
        }

        if (attempt == null) {
            log.warn("Payment attempt not found for webhook event: orderId={}, paymentId={}",
                    event.getGatewayOrderId(), event.getGatewayPaymentId());
            processing.setStatus("FAILED_RETRYABLE");
            processing.setLastErrorMessage("Associated PaymentAttempt not found");
            eventProcessingRepository.save(processing);
            return;
        }

        // Tier 3: Lock Order FOR UPDATE
        Order order = orderRepository.findByIdForUpdate(attempt.getOrder().getId()).orElseThrow();

        // Tier 4: Lock PaymentAttempt FOR UPDATE
        PaymentAttempt lockedAttempt = paymentAttemptRepository.findByIdForUpdate(attempt.getId()).orElseThrow();

        // Prevent duplicate capture
        if ("CAPTURED".equalsIgnoreCase(lockedAttempt.getGatewayCaptureStatus()) ||
            order.getPaymentStatus() == OrderPaymentStatus.PAID) {
            log.info("Payment attempt {} already captured; skipping capture logic", lockedAttempt.getId());
            processing.setStatus("PROCESSED");
            processing.setCompletedAt(Instant.now());
            eventProcessingRepository.save(processing);
            return;
        }

        // Validation for payment.failed
        if ("payment.failed".equalsIgnoreCase(event.getEventType())) {
            lockedAttempt.setGatewayCaptureStatus("FAILED");
            paymentAttemptRepository.save(lockedAttempt);
            order.setPaymentStatus(OrderPaymentStatus.FAILED);
            orderRepository.save(order);
            processing.setStatus("PROCESSED");
            processing.setCompletedAt(Instant.now());
            eventProcessingRepository.save(processing);
            notificationService.sendNotification(
                    order.getFarmerUser(),
                    "PAYMENT_FAILED",
                    "Payment Failed",
                    "Payment for order " + order.getOrderNumber() + " failed. Please retry payment.",
                    "ORDER",
                    order.getId()
            );
            return;
        }

        // Validation for refunds
        if ("refund.processed".equalsIgnoreCase(event.getEventType()) || "payment.refunded".equalsIgnoreCase(event.getEventType())) {
            lockedAttempt.setRefundStatus("REFUNDED");
            paymentAttemptRepository.save(lockedAttempt);
            order.setPaymentStatus(OrderPaymentStatus.REFUNDED);
            orderRepository.save(order);
            processing.setStatus("PROCESSED");
            processing.setCompletedAt(Instant.now());
            eventProcessingRepository.save(processing);
            notificationService.sendNotification(
                    order.getFarmerUser(),
                    "PAYMENT_REFUNDED",
                    "Payment Refunded",
                    "Payment for order " + order.getOrderNumber() + " has been refunded.",
                    "ORDER",
                    order.getId()
            );
            notificationService.sendNotification(
                    order.getSeller().getUser(),
                    "PAYMENT_REFUNDED",
                    "Payment Refunded",
                    "Payment for order " + order.getOrderNumber() + " has been refunded to customer.",
                    "ORDER",
                    order.getId()
            );
            return;
        }

        // Validate amount match
        if (event.getAmountInPaise() != lockedAttempt.getAmountInPaise()) {
            log.error("Amount mismatch for attempt {}: expected {}, received {}",
                    lockedAttempt.getId(), lockedAttempt.getAmountInPaise(), event.getAmountInPaise());

            PaymentReconciliationDiscrepancy discrepancy = new PaymentReconciliationDiscrepancy();
            discrepancy.setPaymentAttempt(lockedAttempt);
            discrepancy.setEventId(event.getEventId());
            discrepancy.setMismatchType("AMOUNT_MISMATCH");
            discrepancy.setExpectedValue(String.valueOf(lockedAttempt.getAmountInPaise()));
            discrepancy.setReceivedValue(String.valueOf(event.getAmountInPaise()));
            discrepancy.setRawPayload(event.getPayload());
            discrepancyRepository.save(discrepancy);

            lockedAttempt.setReconciliationStatus("AMOUNT_MISMATCH");
            paymentAttemptRepository.save(lockedAttempt);

            processing.setStatus("FAILED_TERMINAL");
            processing.setLastErrorMessage("Amount mismatch");
            eventProcessingRepository.save(processing);
            return;
        }

        // Successful Capture
        lockedAttempt.setGatewayCaptureStatus("CAPTURED");
        lockedAttempt.setGatewayPaymentId(event.getGatewayPaymentId());
        lockedAttempt.setReconciledAt(Instant.now());
        paymentAttemptRepository.save(lockedAttempt);

        order.setPaidAmountInPaise(order.getTotalAmountInPaise());
        order.setPaymentStatus(OrderPaymentStatus.PAID);
        orderRepository.save(order);

        processing.setStatus("PROCESSED");
        processing.setCompletedAt(Instant.now());
        eventProcessingRepository.save(processing);

        notificationService.sendNotification(
                order.getFarmerUser(),
                "PAYMENT_SUCCESSFUL",
                "Payment Successful",
                "Payment of ₹" + (order.getPaidAmountInPaise() / 100.0) + " received for order " + order.getOrderNumber(),
                "ORDER",
                order.getId()
        );
        notificationService.sendNotification(
                order.getSeller().getUser(),
                "PAYMENT_SUCCESSFUL",
                "Payment Received",
                "Customer completed online payment for order " + order.getOrderNumber(),
                "ORDER",
                order.getId()
        );

        log.info("Order {} confirmed PAID via webhook event {}", order.getOrderNumber(), event.getEventId());
    }

    @Override
    @Transactional
    public int processPendingWebhookEvents() {
        List<PaymentEventProcessing> processable = eventProcessingRepository
                .findProcessableEventsForUpdate(Instant.now(), PageRequest.of(0, 50));

        int count = 0;
        for (PaymentEventProcessing processing : processable) {
            UUID workerToken = UUID.randomUUID();
            processing.setLeaseToken(workerToken);
            processing.setLeaseExpiresAt(Instant.now().plus(Duration.ofMinutes(5)));
            processing.setAttemptCount(processing.getAttemptCount() + 1);
            eventProcessingRepository.save(processing);

            try {
                processEventRecord(processing.getPaymentEvent(), processing);
                count++;
            } catch (Exception e) {
                log.error("Failed to process event {}: {}", processing.getPaymentEvent().getEventId(), e.getMessage());
                processing.setStatus("FAILED_RETRYABLE");
                processing.setLastErrorMessage(e.getMessage());
                eventProcessingRepository.save(processing);
            }
        }
        return count;
    }
}
