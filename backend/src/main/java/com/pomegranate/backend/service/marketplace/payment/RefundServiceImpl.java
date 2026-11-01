package com.pomegranate.backend.service.marketplace.payment;

import com.pomegranate.backend.dto.marketplace.RefundRequestDTO;
import com.pomegranate.backend.dto.marketplace.RefundResponseDTO;
import com.pomegranate.backend.entity.User;
import com.pomegranate.backend.entity.marketplace.Order;
import com.pomegranate.backend.entity.marketplace.OrderPaymentStatus;
import com.pomegranate.backend.entity.marketplace.PaymentAttempt;
import com.pomegranate.backend.entity.marketplace.PaymentRefundRecord;
import com.pomegranate.backend.exception.BadRequestException;
import com.pomegranate.backend.exception.ForbiddenException;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.repository.marketplace.OrderRepository;
import com.pomegranate.backend.repository.marketplace.PaymentAttemptRepository;
import com.pomegranate.backend.repository.marketplace.PaymentRefundRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class RefundServiceImpl implements RefundService {

    private static final Logger log = LoggerFactory.getLogger(RefundServiceImpl.class);

    private final OrderRepository orderRepository;
    private final PaymentAttemptRepository paymentAttemptRepository;
    private final PaymentRefundRecordRepository refundRecordRepository;
    private final UserRepository userRepository;
    private final PaymentGatewayProvider gatewayProvider;

    public RefundServiceImpl(
            OrderRepository orderRepository,
            PaymentAttemptRepository paymentAttemptRepository,
            PaymentRefundRecordRepository refundRecordRepository,
            UserRepository userRepository,
            PaymentGatewayProvider gatewayProvider) {
        this.orderRepository = orderRepository;
        this.paymentAttemptRepository = paymentAttemptRepository;
        this.refundRecordRepository = refundRecordRepository;
        this.userRepository = userRepository;
        this.gatewayProvider = gatewayProvider;
    }

    private User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    @Override
    @Transactional
    public RefundResponseDTO initiateRefund(String requestedByUsername, RefundRequestDTO request) {
        User user = getUserByUsername(requestedByUsername);

        PaymentAttempt attempt = paymentAttemptRepository.findById(request.getPaymentAttemptId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment attempt not found: " + request.getPaymentAttemptId()));

        // Tier 3: Lock Order FOR UPDATE
        Order order = orderRepository.findByIdForUpdate(attempt.getOrder().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + attempt.getOrder().getId()));

        // Tier 4: Lock PaymentAttempt FOR UPDATE
        PaymentAttempt lockedAttempt = paymentAttemptRepository.findByIdForUpdate(attempt.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment attempt not found"));

        boolean isSeller = order.getSeller().getUser().getId().equals(user.getId());
        boolean isFarmer = order.getFarmerUser().getId().equals(user.getId());
        boolean isAdmin = user.getRole() == com.pomegranate.backend.entity.Role.ROLE_ADMIN;

        if (!isSeller && !isFarmer && !isAdmin) {
            throw new ForbiddenException("Not authorized to refund this payment");
        }

        if (!"CAPTURED".equalsIgnoreCase(lockedAttempt.getGatewayCaptureStatus()) &&
            order.getPaymentStatus() != OrderPaymentStatus.PAID &&
            order.getPaymentStatus() != OrderPaymentStatus.PARTIALLY_REFUNDED) {
            throw new BadRequestException("Cannot refund uncaptured or unpaid order");
        }

        // Prevent refund over-commitment
        long alreadyCommitted = refundRecordRepository.sumCommittedRefundAmountByPaymentAttemptId(lockedAttempt.getId());
        long remainingRefundable = lockedAttempt.getAmountInPaise() - alreadyCommitted;

        if (request.getAmountInPaise() > remainingRefundable) {
            throw new BadRequestException("Requested refund amount (" + request.getAmountInPaise() +
                    " paise) exceeds remaining refundable balance (" + remainingRefundable + " paise)");
        }

        UUID refundRequestId = UUID.randomUUID();
        PaymentRefundRecord record = new PaymentRefundRecord();
        record.setPaymentAttempt(lockedAttempt);
        record.setRefundRequestId(refundRequestId);
        record.setAmountInPaise(request.getAmountInPaise());
        record.setCurrency(lockedAttempt.getCurrency());
        record.setReason(request.getReason());
        record.setStatus("INITIATED");
        record = refundRecordRepository.save(record);

        RefundResult result = gatewayProvider.initiateRefund(lockedAttempt, record);
        if (result.isSuccess()) {
            record.setStatus("SUCCEEDED");
            record.setGatewayRefundId(result.getGatewayRefundId());
            record.setCompletedAt(Instant.now());
            refundRecordRepository.save(record);

            long totalRefundedAfterThis = alreadyCommitted + request.getAmountInPaise();
            long newPaidBalance = Math.max(0, lockedAttempt.getAmountInPaise() - totalRefundedAfterThis);
            order.setPaidAmountInPaise(newPaidBalance);

            if (newPaidBalance == 0) {
                order.setPaymentStatus(OrderPaymentStatus.REFUNDED);
                lockedAttempt.setRefundStatus("REFUNDED");
            } else {
                order.setPaymentStatus(OrderPaymentStatus.PARTIALLY_REFUNDED);
                lockedAttempt.setRefundStatus("PARTIALLY_REFUNDED");
            }

            orderRepository.save(order);
            paymentAttemptRepository.save(lockedAttempt);

            log.info("Refund {} succeeded: {} paise refunded for order {}",
                    result.getGatewayRefundId(), request.getAmountInPaise(), order.getOrderNumber());
        } else {
            record.setStatus("FAILED");
            refundRecordRepository.save(record);
            throw new BadRequestException("Payment gateway refund failed: " + result.getErrorMessage());
        }

        RefundResponseDTO response = new RefundResponseDTO();
        response.setId(record.getId());
        response.setPaymentAttemptId(lockedAttempt.getId());
        response.setRefundRequestId(record.getRefundRequestId());
        response.setGatewayRefundId(record.getGatewayRefundId());
        response.setAmountInPaise(record.getAmountInPaise());
        response.setStatus(record.getStatus());
        response.setReason(record.getReason());
        response.setInitiatedAt(record.getInitiatedAt());
        response.setCompletedAt(record.getCompletedAt());
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RefundResponseDTO> getRefundsForPayment(Long paymentAttemptId, String username) {
        User user = getUserByUsername(username);
        PaymentAttempt attempt = paymentAttemptRepository.findById(paymentAttemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment attempt not found: " + paymentAttemptId));

        boolean isSeller = attempt.getSeller().getUser().getId().equals(user.getId());
        boolean isFarmer = attempt.getFarmer().getId().equals(user.getId());
        boolean isAdmin = user.getRole() == com.pomegranate.backend.entity.Role.ROLE_ADMIN;

        if (!isSeller && !isFarmer && !isAdmin) {
            throw new ForbiddenException("Not authorized to view refunds for this payment");
        }

        return refundRecordRepository.findByPaymentAttemptId(paymentAttemptId).stream().map(r -> {
            RefundResponseDTO dto = new RefundResponseDTO();
            dto.setId(r.getId());
            dto.setPaymentAttemptId(r.getPaymentAttempt().getId());
            dto.setRefundRequestId(r.getRefundRequestId());
            dto.setGatewayRefundId(r.getGatewayRefundId());
            dto.setAmountInPaise(r.getAmountInPaise());
            dto.setStatus(r.getStatus());
            dto.setReason(r.getReason());
            dto.setInitiatedAt(r.getInitiatedAt());
            dto.setCompletedAt(r.getCompletedAt());
            return dto;
        }).collect(Collectors.toList());
    }
}
