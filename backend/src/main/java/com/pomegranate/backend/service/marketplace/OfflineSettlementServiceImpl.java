package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.*;
import com.pomegranate.backend.entity.User;
import com.pomegranate.backend.entity.marketplace.*;
import com.pomegranate.backend.exception.BadRequestException;
import com.pomegranate.backend.exception.ForbiddenException;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.repository.marketplace.OrderRepository;
import com.pomegranate.backend.repository.marketplace.OrderSettlementDisputeRepository;
import com.pomegranate.backend.repository.marketplace.OrderSettlementReceiptRepository;
import com.pomegranate.backend.repository.marketplace.SellerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
public class OfflineSettlementServiceImpl implements OfflineSettlementService {

    private static final Logger log = LoggerFactory.getLogger(OfflineSettlementServiceImpl.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OrderRepository orderRepository;
    private final SellerRepository sellerRepository;
    private final OrderSettlementReceiptRepository receiptRepository;
    private final OrderSettlementDisputeRepository disputeRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public OfflineSettlementServiceImpl(
            OrderRepository orderRepository,
            SellerRepository sellerRepository,
            OrderSettlementReceiptRepository receiptRepository,
            OrderSettlementDisputeRepository disputeRepository,
            UserRepository userRepository,
            NotificationService notificationService) {
        this.orderRepository = orderRepository;
        this.sellerRepository = sellerRepository;
        this.receiptRepository = receiptRepository;
        this.disputeRepository = disputeRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    private User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    private Seller getActiveSellerByUsername(String username) {
        User user = getUserByUsername(username);
        return sellerRepository.findByUserId(user.getId())
                .filter(Seller::isActive)
                .orElseThrow(() -> new ForbiddenException("Active seller profile required"));
    }

    private String generateReceiptNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        int suffix = 1000 + RANDOM.nextInt(9000);
        return "RCP-" + datePart + "-" + suffix;
    }

    @Override
    @Transactional
    public OfflineSettlementReceiptDTO settleOfflinePayment(String sellerUsername, OfflineSettlementRequest request) {
        String sType = (request.getSettlementType() != null && !request.getSettlementType().isBlank())
                ? request.getSettlementType().trim().toUpperCase() : "CASH_ON_DELIVERY";

        if (!java.util.List.of("UPI_DIRECT", "BANK_TRANSFER_NEFT_RTGS", "CASH_ON_DELIVERY").contains(sType)) {
            throw new BadRequestException("Invalid settlement type: '" + request.getSettlementType() +
                "'. Offline settlement only accepts UPI_DIRECT, BANK_TRANSFER_NEFT_RTGS, CASH_ON_DELIVERY.");
        }

        Seller seller = getActiveSellerByUsername(sellerUsername);

        // Tier 3: Lock Order FOR UPDATE
        Order order = orderRepository.findByIdForUpdate(request.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + request.getOrderId()));

        if (!order.getSeller().getId().equals(seller.getId())) {
            throw new ForbiddenException("Order does not belong to the calling seller");
        }

        if (order.getPaymentStatus() == OrderPaymentStatus.PAID ||
            order.getPaymentStatus() == OrderPaymentStatus.OFFLINE_SETTLEMENT_CONFIRMED) {
            throw new BadRequestException("Order payment is already settled in full");
        }

        long remainingBalance = order.getTotalAmountInPaise() - order.getPaidAmountInPaise();
        if (request.getAmountInPaise() > remainingBalance) {
            throw new BadRequestException("Settlement amount (" + request.getAmountInPaise() +
                    " paise) exceeds remaining balance (" + remainingBalance + " paise)");
        }

        long newPaid = order.getPaidAmountInPaise() + request.getAmountInPaise();
        order.setPaidAmountInPaise(newPaid);

        if (newPaid >= order.getTotalAmountInPaise()) {
            order.setPaymentStatus(OrderPaymentStatus.OFFLINE_SETTLEMENT_CONFIRMED);
        }

        order = orderRepository.save(order);

        String receiptNum = generateReceiptNumber();

        // Save immutable financial evidence record
        OrderSettlementReceipt receipt = new OrderSettlementReceipt();
        receipt.setOrder(order);
        receipt.setSeller(seller);
        receipt.setSettlementType(sType);
        receipt.setSettlementReference(receiptNum);
        receipt.setAmountInPaise(request.getAmountInPaise());
        receipt.setCurrency("INR");
        receipt.setConfirmedByUser(seller.getUser());
        receipt.setReceiptDocumentUrl("/api/v1/orders/" + order.getId() + "/receipts/" + receiptNum);
        receipt = receiptRepository.save(receipt);

        log.info("Offline settlement recorded for order {}: {} paise received, receipt {}",
                order.getOrderNumber(), request.getAmountInPaise(), receiptNum);

        notificationService.sendNotification(
                order.getFarmerUser(),
                "OFFLINE_SETTLEMENT_RECORDED",
                "Payment Receipt Issued",
                "A physical payment of ₹" + (receipt.getAmountInPaise() / 100.0) + " was recorded for order " + order.getOrderNumber(),
                "ORDER",
                order.getId()
        );

        OfflineSettlementReceiptDTO dto = new OfflineSettlementReceiptDTO();
        dto.setReceiptNumber(receiptNum);
        dto.setOrderId(order.getId());
        dto.setOrderNumber(order.getOrderNumber());
        dto.setTotalAmountInPaise(order.getTotalAmountInPaise());
        dto.setAmountPaidInPaise(order.getPaidAmountInPaise());
        dto.setPaymentStatus(order.getPaymentStatus());
        dto.setFulfillmentStatus(order.getFulfillmentStatus());
        dto.setSettledAt(receipt.getConfirmedAt());
        dto.setReferenceNote(request.getReferenceNote());
        return dto;
    }

    @Override
    @Transactional
    public DisputeResponseDTO raiseDispute(String farmerUsername, DisputeCreateRequest request) {
        User farmer = getUserByUsername(farmerUsername);

        OrderSettlementReceipt receipt = receiptRepository.findById(request.getReceiptId())
                .orElseThrow(() -> new ResourceNotFoundException("Receipt not found: " + request.getReceiptId()));

        if (!receipt.getOrder().getFarmerUser().getId().equals(farmer.getId())) {
            throw new ForbiddenException("Not authorized to dispute this receipt");
        }

        OrderSettlementDispute dispute = new OrderSettlementDispute();
        dispute.setReceipt(receipt);
        dispute.setDisputeReason(request.getDisputeReason());
        dispute.setRaisedByUser(farmer);
        dispute.setDisputeStatus("OPEN");
        dispute = disputeRepository.save(dispute);

        log.info("Dispute #{} raised by farmer {} on receipt {}", dispute.getId(), farmerUsername, receipt.getSettlementReference());

        notificationService.sendNotification(
                receipt.getOrder().getSeller().getUser(),
                "OFFLINE_DISPUTE_RAISED",
                "Settlement Dispute Raised",
                "Farmer raised a dispute on receipt " + receipt.getSettlementReference() + ": " + dispute.getDisputeReason(),
                "ORDER_SETTLEMENT_DISPUTE",
                dispute.getId()
        );
        notificationService.notifyAdmins(
                "OFFLINE_DISPUTE_RAISED",
                "New Settlement Dispute",
                "Dispute #" + dispute.getId() + " raised on receipt " + receipt.getSettlementReference(),
                "ORDER_SETTLEMENT_DISPUTE",
                dispute.getId()
        );

        DisputeResponseDTO dto = new DisputeResponseDTO();
        dto.setId(dispute.getId());
        dto.setReceiptId(receipt.getId());
        dto.setDisputeReason(dispute.getDisputeReason());
        dto.setDisputeStatus(dispute.getDisputeStatus());
        dto.setRaisedByUsername(farmer.getUsername());
        dto.setRaisedAt(dispute.getRaisedAt());
        return dto;
    }

    @Override
    @Transactional
    public DisputeResponseDTO resolveDispute(String adminUsername, Long disputeId, DisputeResolveRequest request) {
        User admin = getUserByUsername(adminUsername);
        if (admin.getRole() != com.pomegranate.backend.entity.Role.ROLE_ADMIN) {
            throw new ForbiddenException("Admin role required to resolve settlement disputes");
        }

        OrderSettlementDispute dispute = disputeRepository.findById(disputeId)
                .orElseThrow(() -> new ResourceNotFoundException("Dispute not found: " + disputeId));

        dispute.setDisputeStatus(request.getDisputeStatus());
        dispute.setResolvedByUser(admin);
        dispute.setResolutionNotes(request.getResolutionNotes());
        dispute.setResolvedAt(Instant.now());
        dispute = disputeRepository.save(dispute);

        log.info("Dispute #{} resolved as {} by admin {}", dispute.getId(), dispute.getDisputeStatus(), adminUsername);

        notificationService.sendNotification(
                dispute.getRaisedByUser(),
                "OFFLINE_DISPUTE_RESOLVED",
                "Dispute Resolved",
                "Your settlement dispute on receipt " + dispute.getReceipt().getSettlementReference() + " has been resolved: " + dispute.getDisputeStatus(),
                "ORDER_SETTLEMENT_DISPUTE",
                dispute.getId()
        );
        notificationService.sendNotification(
                dispute.getReceipt().getOrder().getSeller().getUser(),
                "OFFLINE_DISPUTE_RESOLVED",
                "Dispute Resolved",
                "Settlement dispute on receipt " + dispute.getReceipt().getSettlementReference() + " resolved by admin: " + dispute.getDisputeStatus(),
                "ORDER_SETTLEMENT_DISPUTE",
                dispute.getId()
        );

        DisputeResponseDTO dto = new DisputeResponseDTO();
        dto.setId(dispute.getId());
        dto.setReceiptId(dispute.getReceipt().getId());
        dto.setDisputeReason(dispute.getDisputeReason());
        dto.setDisputeStatus(dispute.getDisputeStatus());
        dto.setRaisedByUsername(dispute.getRaisedByUser().getUsername());
        dto.setResolvedByUsername(admin.getUsername());
        dto.setResolutionNotes(dispute.getResolutionNotes());
        dto.setRaisedAt(dispute.getRaisedAt());
        dto.setResolvedAt(dispute.getResolvedAt());
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<DisputeResponseDTO> getDisputes(String username) {
        return disputeRepository.findAll().stream().map(d -> {
            DisputeResponseDTO dto = new DisputeResponseDTO();
            dto.setId(d.getId());
            dto.setReceiptId(d.getReceipt().getId());
            dto.setDisputeReason(d.getDisputeReason());
            dto.setDisputeStatus(d.getDisputeStatus());
            dto.setRaisedByUsername(d.getRaisedByUser().getUsername());
            if (d.getResolvedByUser() != null) {
                dto.setResolvedByUsername(d.getResolvedByUser().getUsername());
            }
            dto.setResolutionNotes(d.getResolutionNotes());
            dto.setRaisedAt(d.getRaisedAt());
            dto.setResolvedAt(d.getResolvedAt());
            return dto;
        }).collect(java.util.stream.Collectors.toList());
    }
}
