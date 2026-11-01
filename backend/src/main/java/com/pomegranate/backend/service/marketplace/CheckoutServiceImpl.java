package com.pomegranate.backend.service.marketplace;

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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CheckoutServiceImpl implements CheckoutService {

    private static final Logger log = LoggerFactory.getLogger(CheckoutServiceImpl.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final QuotationRepository quotationRepository;
    private final QuotationRevisionRepository revisionRepository;
    private final QuotationRevisionItemRepository revisionItemRepository;
    private final InventoryReservationRepository reservationRepository;
    private final SellerInventoryRepository inventoryRepository;
    private final SellerRepository sellerRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public CheckoutServiceImpl(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            QuotationRepository quotationRepository,
            QuotationRevisionRepository revisionRepository,
            QuotationRevisionItemRepository revisionItemRepository,
            InventoryReservationRepository reservationRepository,
            SellerInventoryRepository inventoryRepository,
            SellerRepository sellerRepository,
            UserRepository userRepository,
            NotificationService notificationService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.quotationRepository = quotationRepository;
        this.revisionRepository = revisionRepository;
        this.revisionItemRepository = revisionItemRepository;
        this.reservationRepository = reservationRepository;
        this.inventoryRepository = inventoryRepository;
        this.sellerRepository = sellerRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    private User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    private String generateOrderNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        int suffix = 1000 + RANDOM.nextInt(9000);
        return "ORD-" + datePart + "-" + suffix;
    }

    @Override
    @Transactional
    public CheckoutResponse checkoutOrder(String farmerUsername, CheckoutRequest request) {
        User farmer = getUserByUsername(farmerUsername);

        // Tier 2: Lock Quotation FOR UPDATE
        Quotation quotation = quotationRepository.findByIdForUpdate(request.getQuotationId())
                .orElseThrow(() -> new ResourceNotFoundException("Quotation not found: " + request.getQuotationId()));

        if (!quotation.getTreatmentRequest().getFarmerUser().getId().equals(farmer.getId())) {
            throw new ForbiddenException("Quotation does not belong to the authenticated farmer");
        }
        if (quotation.getStatus() != QuotationStatus.ACCEPTED || quotation.getAcceptedRevisionNumber() == null) {
            throw new BadRequestException("Only accepted quotations can be checked out");
        }

        if (request.getPaymentMethod() != null && !request.getPaymentMethod().isBlank()) {
            String pm = request.getPaymentMethod().trim().toUpperCase();
            boolean validOnline = List.of("ONLINE", "ONLINE_GATEWAY", "ONLINE_RAZORPAY", "ONLINE_UPI", "ONLINE_CARD", "ONLINE_NETBANKING").contains(pm);
            boolean validOffline = List.of("OFFLINE_CASH", "OFFLINE_CASH_ON_DELIVERY", "OFFLINE_DIRECT_UPI", "OFFLINE_DIRECT_BANK_TRANSFER").contains(pm);
            if (!validOnline && !validOffline) {
                throw new BadRequestException("Invalid payment method: '" + request.getPaymentMethod() +
                    "'. Must be an approved online gateway method or direct offline settlement method.");
            }
        }

        Optional<Order> existingOrder = orderRepository.findByQuotationId(quotation.getId());
        if (existingOrder.isPresent()) {
            throw new BadRequestException("An order already exists for this quotation: " + existingOrder.get().getOrderNumber());
        }

        int acceptedRevNum = quotation.getAcceptedRevisionNumber();
        QuotationRevision revision = revisionRepository.findByQuotationIdAndRevisionNumber(quotation.getId(), acceptedRevNum)
                .orElseThrow(() -> new ResourceNotFoundException("Accepted quotation revision not found: " + acceptedRevNum));

        List<QuotationRevisionItem> revItems = revisionItemRepository
                .findByQuotationIdAndRevisionNumberOrderBySellerInventoryIdAsc(quotation.getId(), acceptedRevNum);
        if (revItems.isEmpty()) {
            throw new BadRequestException("Quotation revision has no items to order");
        }

        // Tier 5: Lock SellerInventory in ascending order
        List<Long> inventoryIds = revItems.stream()
                .map(it -> it.getSellerInventory().getId())
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        List<SellerInventory> lockedInventories = inventoryRepository.findAllByIdInOrderByIdAscForUpdate(inventoryIds);
        Map<Long, SellerInventory> invMap = lockedInventories.stream()
                .collect(Collectors.toMap(SellerInventory::getId, inv -> inv));

        // Tier 6: Fetch and lock active reservations for this quotation
        List<InventoryReservation> activeReservations = reservationRepository
                .findByQuotationIdAndRevisionNumberAndStatus(quotation.getId(), acceptedRevNum, ReservationStatus.ACTIVE);
        if (activeReservations.isEmpty()) {
            throw new BadRequestException("No active inventory reservations found for accepted quotation. Reservations may have expired.");
        }

        // Tier 4: Create Order
        long totalPaise = revision.getTotalAmount().multiply(BigDecimal.valueOf(100)).longValue();
        Order order = new Order();
        order.setOrderNumber(generateOrderNumber());
        order.setQuotationId(quotation.getId());
        order.setAcceptedRevisionNumber(acceptedRevNum);
        order.setFarmerUser(farmer);
        order.setSeller(quotation.getSeller());
        order.setTotalAmountInPaise(totalPaise);
        order.setPaidAmountInPaise(0L);
        order.setCurrency("INR");
        order.setPaymentStatus(OrderPaymentStatus.PENDING);
        order.setFulfillmentStatus(OrderFulfillmentStatus.CREATED);
        order.setShippingAddress(request.getShippingAddress());
        order.setContactPhone(request.getContactPhone());
        order = orderRepository.save(order);

        List<QuotationItemDTO> itemDTOs = new ArrayList<>();

        for (QuotationRevisionItem revItem : revItems) {
            InventoryReservation matchingRes = activeReservations.stream()
                    .filter(r -> r.getSellerInventory().getId().equals(revItem.getSellerInventory().getId()))
                    .findFirst()
                    .orElseThrow(() -> new BadRequestException("Missing active reservation for product: " + revItem.getProduct().getBrandName()));

            // Deduct stock permanently: stock_quantity -= quantity, reserved_quantity -= quantity
            SellerInventory inv = invMap.get(revItem.getSellerInventory().getId());
            if (inv != null) {
                inv.setStockQuantity(inv.getStockQuantity() - matchingRes.getReservedQuantity());
                inv.setReservedQuantity(Math.max(0, inv.getReservedQuantity() - matchingRes.getReservedQuantity()));
                inventoryRepository.save(inv);
            }

            // Convert reservation
            matchingRes.setStatus(ReservationStatus.CONVERTED_TO_ORDER);
            matchingRes.setOrder(order);
            reservationRepository.save(matchingRes);

            // Create OrderItem
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setReservation(matchingRes);
            orderItem.setQuotationId(quotation.getId());
            orderItem.setRevisionNumber(acceptedRevNum);
            orderItem.setSellerInventory(inv != null ? inv : revItem.getSellerInventory());
            orderItem.setProduct(revItem.getProduct());
            orderItem.setQuantity(revItem.getQuantity());
            orderItem.setUnitPrice(revItem.getUnitPrice());
            orderItem.setHsnCode(revItem.getHsnCode());
            orderItem.setTaxJurisdiction(revItem.getTaxJurisdiction());
            orderItem.setCgstRate(revItem.getCgstRate());
            orderItem.setSgstRate(revItem.getSgstRate());
            orderItem.setUtgstRate(revItem.getUtgstRate());
            orderItem.setIgstRate(revItem.getIgstRate());
            orderItem.setTaxAmount(revItem.getTaxAmount());
            orderItem.setLineTotal(revItem.getLineTotal());
            orderItemRepository.save(orderItem);

            QuotationItemDTO itemDTO = new QuotationItemDTO();
            itemDTO.setId(orderItem.getId());
            itemDTO.setSellerInventoryId(orderItem.getSellerInventory().getId());
            itemDTO.setProductId(orderItem.getProduct().getId());
            itemDTO.setProductName(orderItem.getProduct().getBrandName());
            itemDTO.setQuantity(orderItem.getQuantity());
            itemDTO.setUnitPrice(orderItem.getUnitPrice());
            itemDTO.setHsnCode(orderItem.getHsnCode());
            itemDTO.setTaxJurisdiction(orderItem.getTaxJurisdiction());
            itemDTO.setCgstRate(orderItem.getCgstRate());
            itemDTO.setSgstRate(orderItem.getSgstRate());
            itemDTO.setUtgstRate(orderItem.getUtgstRate());
            itemDTO.setIgstRate(orderItem.getIgstRate());
            itemDTO.setTaxRate(orderItem.getCgstRate().add(orderItem.getSgstRate()).add(orderItem.getUtgstRate()).add(orderItem.getIgstRate()));
            itemDTO.setTaxAmount(orderItem.getTaxAmount());
            itemDTO.setLineTotal(orderItem.getLineTotal());

            String label;
            if (orderItem.getIgstRate().compareTo(BigDecimal.ZERO) > 0) {
                label = "IGST";
            } else if (orderItem.getUtgstRate().compareTo(BigDecimal.ZERO) > 0) {
                label = "CGST + UTGST";
            } else if (orderItem.getSgstRate().compareTo(BigDecimal.ZERO) > 0) {
                label = "CGST + SGST";
            } else {
                label = "EXEMPT_0%";
            }
            itemDTO.setTaxComponentLabel(label);
            itemDTOs.add(itemDTO);
        }

        log.info("Order {} created from quotation ID {} (total paise: {})",
                order.getOrderNumber(), quotation.getId(), totalPaise);

        notificationService.sendNotification(
                quotation.getSeller().getUser(),
                "QUOTATION_ACCEPTED",
                "Quotation Accepted",
                "Farmer " + farmer.getUsername() + " accepted quotation QUO-" + quotation.getId() + " (Order " + order.getOrderNumber() + ")",
                "ORDER",
                order.getId()
        );
        notificationService.sendNotification(
                farmer,
                "ORDER_CREATED",
                "Order Placed",
                "Your order " + order.getOrderNumber() + " has been confirmed and placed with " + quotation.getSeller().getBusinessName(),
                "ORDER",
                order.getId()
        );
        notificationService.sendNotification(
                quotation.getSeller().getUser(),
                "ORDER_CREATED",
                "New Order Received",
                "New order " + order.getOrderNumber() + " received from farmer " + farmer.getUsername(),
                "ORDER",
                order.getId()
        );

        return mapOrderToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public CheckoutResponse getOrderById(Long orderId, String username) {
        User user = getUserByUsername(username);
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        boolean isFarmer = order.getFarmerUser().getId().equals(user.getId());
        boolean isSeller = order.getSeller().getUser().getId().equals(user.getId());
        boolean isAdmin = user.getRole() == com.pomegranate.backend.entity.Role.ROLE_ADMIN;
        if (!isFarmer && !isSeller && !isAdmin) {
            throw new ForbiddenException("Not authorized to view this order");
        }

        return mapOrderToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CheckoutResponse> getOrdersForFarmer(String farmerUsername) {
        User farmer = getUserByUsername(farmerUsername);
        List<Order> orders = orderRepository.findByFarmerUserIdOrderByCreatedAtDesc(farmer.getId());
        return orders.stream().map(this::mapOrderToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CheckoutResponse> getOrdersForSeller(String sellerUsername) {
        User user = getUserByUsername(sellerUsername);
        Seller seller = sellerRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile not found for user: " + sellerUsername));
        List<Order> orders = orderRepository.findBySellerIdOrderByCreatedAtDesc(seller.getId());
        return orders.stream().map(this::mapOrderToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CheckoutResponse> getAllOrders(String adminUsername) {
        User user = getUserByUsername(adminUsername);
        if (user.getRole() != com.pomegranate.backend.entity.Role.ROLE_ADMIN) {
            throw new ForbiddenException("Administrator privileges required");
        }
        List<Order> orders = orderRepository.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));
        return orders.stream().map(this::mapOrderToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public CheckoutResponse updateFulfillmentStatus(Long orderId, String username, UpdateFulfillmentRequest request) {
        User user = getUserByUsername(username);
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        boolean isSeller = order.getSeller().getUser().getId().equals(user.getId());
        boolean isFarmer = order.getFarmerUser().getId().equals(user.getId());
        boolean isAdmin = user.getRole() == com.pomegranate.backend.entity.Role.ROLE_ADMIN;

        OrderFulfillmentStatus current = order.getFulfillmentStatus();
        OrderFulfillmentStatus next = request.getStatus();

        if (request.getTrackingNumber() != null && !request.getTrackingNumber().isBlank()) {
            order.setTrackingNumber(request.getTrackingNumber().trim());
        }

        if (next == OrderFulfillmentStatus.CANCELLED) {
            if (isFarmer && current != OrderFulfillmentStatus.CREATED) {
                throw new BadRequestException("Farmers can only cancel orders before seller confirmation");
            }
            if (!isFarmer && !isSeller && !isAdmin) {
                throw new ForbiddenException("Not authorized to cancel this order");
            }
            if (current == OrderFulfillmentStatus.DELIVERED || current == OrderFulfillmentStatus.CANCELLED) {
                throw new BadRequestException("Order in " + current + " status cannot be cancelled");
            }
            if (request.getNotes() != null && !request.getNotes().isBlank()) {
                order.setCancellationReason(request.getNotes().trim());
            }
            restoreInventoryOnCancellation(order);
        } else {
            if (!isSeller && !isAdmin) {
                throw new ForbiddenException("Only the seller or administrator can update order fulfillment status");
            }
            if (current == OrderFulfillmentStatus.DELIVERED) {
                throw new BadRequestException("Delivered order cannot be modified");
            }
            if (current == OrderFulfillmentStatus.CANCELLED) {
                throw new BadRequestException("Cancelled order cannot be updated");
            }
        }

        order.setFulfillmentStatus(next);
        order.setUpdatedAt(Instant.now());
        order = orderRepository.save(order);
        log.info("Order {} fulfillment status updated from {} to {} by user '{}'",
                order.getOrderNumber(), current, next, username);

        notificationService.sendNotification(
                order.getFarmerUser(),
                "ORDER_STATUS_CHANGED",
                "Order Status: " + next,
                "Your order " + order.getOrderNumber() + " status is now " + next + (order.getTrackingNumber() != null ? " (Tracking: " + order.getTrackingNumber() + ")" : ""),
                "ORDER",
                order.getId()
        );
        if (next == OrderFulfillmentStatus.CANCELLED) {
            notificationService.sendNotification(
                    order.getSeller().getUser(),
                    "ORDER_STATUS_CHANGED",
                    "Order Cancelled",
                    "Order " + order.getOrderNumber() + " was cancelled.",
                    "ORDER",
                    order.getId()
            );
        }

        return mapOrderToResponse(order);
    }

    @Override
    @Transactional
    public CheckoutResponse cancelOrder(Long orderId, String username, String reason) {
        User user = getUserByUsername(username);
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        boolean isFarmer = order.getFarmerUser().getId().equals(user.getId());
        boolean isSeller = order.getSeller().getUser().getId().equals(user.getId());
        boolean isAdmin = user.getRole() == com.pomegranate.backend.entity.Role.ROLE_ADMIN;

        if (!isFarmer && !isSeller && !isAdmin) {
            throw new ForbiddenException("Not authorized to cancel this order");
        }

        OrderFulfillmentStatus current = order.getFulfillmentStatus();
        if (current == OrderFulfillmentStatus.DELIVERED) {
            throw new BadRequestException("Delivered orders cannot be cancelled");
        }
        if (current == OrderFulfillmentStatus.CANCELLED) {
            throw new BadRequestException("Order is already cancelled");
        }
        if (isFarmer && current != OrderFulfillmentStatus.CREATED && current != OrderFulfillmentStatus.CONFIRMED) {
            throw new BadRequestException("Farmers can only cancel orders prior to dispatch");
        }

        restoreInventoryOnCancellation(order);

        order.setFulfillmentStatus(OrderFulfillmentStatus.CANCELLED);
        String finalReason = (reason != null && !reason.isBlank()) ? reason.trim() : "Cancelled by " + user.getUsername();
        order.setCancellationReason(finalReason);
        order.setUpdatedAt(Instant.now());
        order = orderRepository.save(order);

        log.info("Order {} cancelled by user '{}' with reason: {}", order.getOrderNumber(), username, finalReason);

        notificationService.sendNotification(
                order.getFarmerUser(),
                "ORDER_CANCELLED",
                "Order Cancelled",
                "Order " + order.getOrderNumber() + " has been cancelled. Reason: " + finalReason,
                "ORDER",
                order.getId()
        );
        notificationService.sendNotification(
                order.getSeller().getUser(),
                "ORDER_CANCELLED",
                "Order Cancelled",
                "Order " + order.getOrderNumber() + " has been cancelled by " + user.getUsername() + ". Reason: " + finalReason,
                "ORDER",
                order.getId()
        );

        return mapOrderToResponse(order);
    }

    private void restoreInventoryOnCancellation(Order order) {
        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());
        for (OrderItem item : items) {
            if (item.getSellerInventory() != null) {
                SellerInventory inv = inventoryRepository.findByIdForUpdate(item.getSellerInventory().getId()).orElse(null);
                if (inv != null) {
                    inv.setStockQuantity(inv.getStockQuantity() + item.getQuantity());
                    inventoryRepository.save(inv);
                }
            }
            if (item.getReservation() != null) {
                InventoryReservation res = item.getReservation();
                res.setStatus(ReservationStatus.RELEASED_CANCELLED);
                reservationRepository.save(res);
            }
        }
    }

    private CheckoutResponse mapOrderToResponse(Order order) {
        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());
        List<QuotationItemDTO> itemDTOs = items.stream().map(it -> {
            QuotationItemDTO dto = new QuotationItemDTO();
            dto.setId(it.getId());
            dto.setSellerInventoryId(it.getSellerInventory().getId());
            dto.setProductId(it.getProduct().getId());
            dto.setProductName(it.getProduct().getBrandName());
            dto.setQuantity(it.getQuantity());
            dto.setUnitPrice(it.getUnitPrice());
            dto.setHsnCode(it.getHsnCode());
            dto.setTaxJurisdiction(it.getTaxJurisdiction());
            dto.setCgstRate(it.getCgstRate());
            dto.setSgstRate(it.getSgstRate());
            dto.setUtgstRate(it.getUtgstRate());
            dto.setIgstRate(it.getIgstRate());
            dto.setTaxRate(it.getCgstRate().add(it.getSgstRate()).add(it.getUtgstRate()).add(it.getIgstRate()));
            dto.setTaxAmount(it.getTaxAmount());
            dto.setLineTotal(it.getLineTotal());

            String label;
            if (it.getIgstRate().compareTo(BigDecimal.ZERO) > 0) {
                label = "IGST";
            } else if (it.getUtgstRate().compareTo(BigDecimal.ZERO) > 0) {
                label = "CGST + UTGST";
            } else if (it.getSgstRate().compareTo(BigDecimal.ZERO) > 0) {
                label = "CGST + SGST";
            } else {
                label = "EXEMPT_0%";
            }
            dto.setTaxComponentLabel(label);
            return dto;
        }).collect(Collectors.toList());

        CheckoutResponse response = new CheckoutResponse();
        response.setOrderId(order.getId());
        response.setOrderNumber(order.getOrderNumber());
        response.setQuotationId(order.getQuotationId());
        response.setAcceptedRevisionNumber(order.getAcceptedRevisionNumber());
        response.setTotalAmountInPaise(order.getTotalAmountInPaise());
        response.setPaidAmountInPaise(order.getPaidAmountInPaise());
        response.setCurrency(order.getCurrency());
        response.setPaymentStatus(order.getPaymentStatus());
        response.setFulfillmentStatus(order.getFulfillmentStatus());
        response.setShippingAddress(order.getShippingAddress());
        response.setContactPhone(order.getContactPhone());
        response.setTrackingNumber(order.getTrackingNumber());
        response.setCancellationReason(order.getCancellationReason());
        response.setCreatedAt(order.getCreatedAt());
        response.setItems(itemDTOs);
        return response;
    }
}
