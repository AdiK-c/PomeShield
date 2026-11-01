package com.pomegranate.backend.service.marketplace;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.pomegranate.backend.dto.marketplace.InvoiceDTO;
import com.pomegranate.backend.dto.marketplace.OfflineSettlementReceiptDTO;
import com.pomegranate.backend.entity.Role;
import com.pomegranate.backend.entity.User;
import com.pomegranate.backend.entity.marketplace.*;
import com.pomegranate.backend.exception.ForbiddenException;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.repository.marketplace.OrderItemRepository;
import com.pomegranate.backend.repository.marketplace.OrderRepository;
import com.pomegranate.backend.repository.marketplace.OrderSettlementReceiptRepository;
import com.pomegranate.backend.repository.marketplace.QuotationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class InvoiceServiceImpl implements InvoiceService {

    private static final Logger log = LoggerFactory.getLogger(InvoiceServiceImpl.class);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm").withZone(ZoneId.of("Asia/Kolkata"));
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd-MMM-yyyy").withZone(ZoneId.of("Asia/Kolkata"));

    // Brand Colors
    private static final Color PRIMARY_GREEN = new Color(30, 86, 49);
    private static final Color ACCENT_GREEN = new Color(46, 117, 89);
    private static final Color TEXT_DARK = new Color(44, 62, 80);
    private static final Color TEXT_MUTED = new Color(127, 140, 141);
    private static final Color TABLE_HEADER_BG = new Color(235, 245, 238);
    private static final Color BORDER_GRAY = new Color(200, 205, 208);
    private static final Color BG_ALT_ROW = new Color(250, 252, 250);

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderSettlementReceiptRepository receiptRepository;
    private final QuotationRepository quotationRepository;
    private final UserRepository userRepository;

    public InvoiceServiceImpl(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            OrderSettlementReceiptRepository receiptRepository,
            QuotationRepository quotationRepository,
            UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.receiptRepository = receiptRepository;
        this.quotationRepository = quotationRepository;
        this.userRepository = userRepository;
    }

    private User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    private void authorizeOrderAccess(Order order, User user) {
        if (user.getRole() == Role.ROLE_ADMIN) {
            return;
        }
        boolean isFarmer = order.getFarmerUser().getId().equals(user.getId());
        boolean isSeller = order.getSeller().getUser().getId().equals(user.getId());
        if (!isFarmer && !isSeller) {
            log.warn("Access denied: User '{}' is not authorized to view invoice for order '{}'", user.getUsername(), order.getOrderNumber());
            throw new ForbiddenException("Not authorized to view or download documents for this order");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceDTO getInvoice(Long orderId, String username) {
        User user = getUserByUsername(username);
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        authorizeOrderAccess(order, user);

        Seller seller = order.getSeller();
        User farmer = order.getFarmerUser();
        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());

        // Fallback for address/district if not directly set on order
        String shippingAddr = order.getShippingAddress();
        String contactPhone = order.getContactPhone();
        String deliveryDistrict = seller.getDistrict();
        String deliveryPincode = seller.getPincode();
        String deliveryState = seller.getGstStateCode();

        Quotation quotation = quotationRepository.findById(order.getQuotationId()).orElse(null);
        if (quotation != null && quotation.getTreatmentRequest() != null) {
            TreatmentRequest tr = quotation.getTreatmentRequest();
            deliveryDistrict = tr.getDeliveryDistrict();
            deliveryPincode = tr.getDeliveryPincode();
            deliveryState = tr.getDeliveryStateCode();
            if (shippingAddr == null || shippingAddr.isBlank()) {
                shippingAddr = tr.getDeliveryTaluka() + ", " + tr.getDeliveryDistrict() + ", PIN: " + tr.getDeliveryPincode();
            }
        }
        if (contactPhone == null || contactPhone.isBlank()) {
            contactPhone = farmer.getPhoneNumber() != null ? farmer.getPhoneNumber() : "N/A";
        }

        InvoiceDTO dto = new InvoiceDTO();
        dto.setInvoiceNumber("INV-" + order.getOrderNumber());
        dto.setInvoiceDate(Instant.now());
        dto.setOrderId(order.getId());
        dto.setOrderNumber(order.getOrderNumber());
        dto.setOrderDate(order.getCreatedAt());
        dto.setQuotationId(order.getQuotationId());
        dto.setAcceptedRevisionNumber(order.getAcceptedRevisionNumber());

        // Seller
        dto.setSellerId(seller.getId());
        dto.setSellerBusinessName(seller.getBusinessName());
        dto.setSellerStoreAddress(seller.getStoreAddress());
        dto.setSellerDistrict(seller.getDistrict());
        dto.setSellerTaluka(seller.getTaluka());
        dto.setSellerPincode(seller.getPincode());
        dto.setSellerGstin(seller.getGstin());
        dto.setSellerGstStateCode(seller.getGstStateCode());
        dto.setSellerTradeLicenseNumber(seller.getTradeLicenseNumber());
        dto.setSellerContactName(seller.getUser().getFullName());
        dto.setSellerEmail(seller.getUser().getEmail());
        dto.setSellerPhone(seller.getUser().getPhoneNumber());

        // Buyer
        dto.setBuyerId(farmer.getId());
        dto.setBuyerName(farmer.getFullName());
        dto.setBuyerEmail(farmer.getEmail());
        dto.setBuyerPhone(contactPhone);
        dto.setShippingAddress(shippingAddr != null ? shippingAddr : "N/A");
        dto.setDeliveryDistrict(deliveryDistrict);
        dto.setDeliveryPincode(deliveryPincode);
        dto.setDeliveryStateCode(deliveryState);

        // Calculate line items and breakdown
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal cgstTotal = BigDecimal.ZERO;
        BigDecimal sgstTotal = BigDecimal.ZERO;
        BigDecimal utgstTotal = BigDecimal.ZERO;
        BigDecimal igstTotal = BigDecimal.ZERO;
        BigDecimal totalTax = BigDecimal.ZERO;
        BigDecimal grandTotal = BigDecimal.ZERO;

        for (OrderItem it : items) {
            InvoiceDTO.InvoiceItemDTO itemDto = new InvoiceDTO.InvoiceItemDTO();
            itemDto.setId(it.getId());
            itemDto.setProductId(it.getProduct().getId());
            itemDto.setProductName(it.getProduct().getBrandName());
            itemDto.setHsnCode(it.getHsnCode());
            itemDto.setQuantity(it.getQuantity());
            itemDto.setUnitPrice(it.getUnitPrice());
            itemDto.setTaxJurisdiction(it.getTaxJurisdiction());

            BigDecimal taxableGross = it.getUnitPrice().multiply(BigDecimal.valueOf(it.getQuantity())).setScale(2, RoundingMode.HALF_UP);
            itemDto.setTaxableGross(taxableGross);
            itemDto.setTaxAmount(it.getTaxAmount());
            itemDto.setLineTotal(it.getLineTotal());

            itemDto.setCgstRate(it.getCgstRate());
            itemDto.setSgstRate(it.getSgstRate());
            itemDto.setUtgstRate(it.getUtgstRate());
            itemDto.setIgstRate(it.getIgstRate());

            String label;
            if (it.getIgstRate().compareTo(BigDecimal.ZERO) > 0) {
                label = "IGST";
                itemDto.setIgstAmount(it.getTaxAmount());
                igstTotal = igstTotal.add(it.getTaxAmount());
            } else if (it.getUtgstRate().compareTo(BigDecimal.ZERO) > 0) {
                label = "CGST + UTGST";
                BigDecimal cgstAmt = taxableGross.multiply(it.getCgstRate()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                BigDecimal utgstAmt = it.getTaxAmount().subtract(cgstAmt);
                itemDto.setCgstAmount(cgstAmt);
                itemDto.setUtgstAmount(utgstAmt);
                cgstTotal = cgstTotal.add(cgstAmt);
                utgstTotal = utgstTotal.add(utgstAmt);
            } else if (it.getSgstRate().compareTo(BigDecimal.ZERO) > 0) {
                label = "CGST + SGST";
                BigDecimal cgstAmt = taxableGross.multiply(it.getCgstRate()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                BigDecimal sgstAmt = it.getTaxAmount().subtract(cgstAmt);
                itemDto.setCgstAmount(cgstAmt);
                itemDto.setSgstAmount(sgstAmt);
                cgstTotal = cgstTotal.add(cgstAmt);
                sgstTotal = sgstTotal.add(sgstAmt);
            } else {
                label = "EXEMPT_0%";
            }
            itemDto.setTaxComponentLabel(label);

            subtotal = subtotal.add(taxableGross);
            totalTax = totalTax.add(it.getTaxAmount());
            grandTotal = grandTotal.add(it.getLineTotal());
            dto.getItems().add(itemDto);
        }

        dto.setSubtotal(subtotal);
        dto.setCgstTotal(cgstTotal);
        dto.setSgstTotal(sgstTotal);
        dto.setUtgstTotal(utgstTotal);
        dto.setIgstTotal(igstTotal);
        dto.setTotalTax(totalTax);
        dto.setGrandTotal(grandTotal);
        dto.setTotalAmountInPaise(order.getTotalAmountInPaise());
        dto.setPaidAmountInPaise(order.getPaidAmountInPaise());
        dto.setCurrency(order.getCurrency());
        dto.setPaymentStatus(order.getPaymentStatus());
        dto.setFulfillmentStatus(order.getFulfillmentStatus());

        // Settlement receipts
        List<OrderSettlementReceipt> receipts = receiptRepository.findByOrderId(order.getId());
        List<OfflineSettlementReceiptDTO> receiptDTOs = receipts.stream().map(r -> {
            OfflineSettlementReceiptDTO rDto = new OfflineSettlementReceiptDTO();
            rDto.setReceiptNumber(r.getSettlementReference());
            rDto.setOrderId(order.getId());
            rDto.setOrderNumber(order.getOrderNumber());
            rDto.setTotalAmountInPaise(order.getTotalAmountInPaise());
            rDto.setAmountPaidInPaise(r.getAmountInPaise());
            rDto.setPaymentStatus(order.getPaymentStatus());
            rDto.setFulfillmentStatus(order.getFulfillmentStatus());
            rDto.setSettledAt(r.getConfirmedAt());
            rDto.setReferenceNote(r.getSettlementType());
            return rDto;
        }).collect(Collectors.toList());
        dto.setSettlementReceipts(receiptDTOs);

        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generateInvoicePdf(Long orderId, String username) {
        InvoiceDTO invoice = getInvoice(orderId, username);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter writer = PdfWriter.getInstance(doc, baos);
            doc.open();

            // Header Banner
            PdfPTable headerTable = new PdfPTable(2);
            headerTable.setWidthPercentage(100);
            headerTable.setWidths(new float[]{60f, 40f});

            // Title and Company
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, PRIMARY_GREEN);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, TEXT_MUTED);
            Font regularFont = FontFactory.getFont(FontFactory.HELVETICA, 9, TEXT_DARK);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, TEXT_DARK);

            PdfPCell leftHeader = new PdfPCell();
            leftHeader.setBorder(Rectangle.NO_BORDER);
            leftHeader.addElement(new Paragraph("TAX INVOICE", titleFont));
            leftHeader.addElement(new Paragraph("PomeShield Agricultural Marketplace", subtitleFont));
            leftHeader.addElement(new Paragraph("Statutory GST / UTGST Invoice", FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, TEXT_MUTED)));
            headerTable.addCell(leftHeader);

            PdfPCell rightHeader = new PdfPCell();
            rightHeader.setBorder(Rectangle.NO_BORDER);
            rightHeader.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph meta = new Paragraph();
            meta.setAlignment(Element.ALIGN_RIGHT);
            meta.add(new Chunk("Invoice No: ", boldFont));
            meta.add(new Chunk(invoice.getInvoiceNumber() + "\n", regularFont));
            meta.add(new Chunk("Date: ", boldFont));
            meta.add(new Chunk(DATE_FORMATTER.format(invoice.getOrderDate()) + "\n", regularFont));
            meta.add(new Chunk("Order No: ", boldFont));
            meta.add(new Chunk(invoice.getOrderNumber() + "\n", regularFont));
            meta.add(new Chunk("Payment Status: ", boldFont));
            meta.add(new Chunk(invoice.getPaymentStatus().name() + "\n", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, invoice.getPaymentStatus() == OrderPaymentStatus.PAID || invoice.getPaymentStatus() == OrderPaymentStatus.OFFLINE_SETTLEMENT_CONFIRMED ? PRIMARY_GREEN : Color.RED)));
            rightHeader.addElement(meta);
            headerTable.addCell(rightHeader);

            doc.add(headerTable);
            doc.add(new Paragraph(" "));

            // Seller and Buyer Cards
            PdfPTable partyTable = new PdfPTable(2);
            partyTable.setWidthPercentage(100);
            partyTable.setWidths(new float[]{50f, 50f});

            // Seller Box
            PdfPCell sellerCell = new PdfPCell();
            sellerCell.setPadding(8);
            sellerCell.setBackgroundColor(BG_ALT_ROW);
            sellerCell.setBorderColor(BORDER_GRAY);
            sellerCell.addElement(new Paragraph("SUPPLIER / SELLER DETAILS", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, PRIMARY_GREEN)));
            sellerCell.addElement(new Paragraph(invoice.getSellerBusinessName(), boldFont));
            sellerCell.addElement(new Paragraph("GSTIN: " + (invoice.getSellerGstin() != null ? invoice.getSellerGstin() : "N/A") + " (State: " + invoice.getSellerGstStateCode() + ")", regularFont));
            sellerCell.addElement(new Paragraph("License No: " + invoice.getSellerTradeLicenseNumber(), regularFont));
            sellerCell.addElement(new Paragraph("Address: " + invoice.getSellerStoreAddress() + ", " + invoice.getSellerTaluka() + ", " + invoice.getSellerDistrict() + " - " + invoice.getSellerPincode(), regularFont));
            sellerCell.addElement(new Paragraph("Phone: " + invoice.getSellerPhone() + " | Email: " + invoice.getSellerEmail(), regularFont));
            partyTable.addCell(sellerCell);

            // Buyer Box
            PdfPCell buyerCell = new PdfPCell();
            buyerCell.setPadding(8);
            buyerCell.setBackgroundColor(BG_ALT_ROW);
            buyerCell.setBorderColor(BORDER_GRAY);
            buyerCell.addElement(new Paragraph("BUYER / RECIPIENT DETAILS", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, PRIMARY_GREEN)));
            buyerCell.addElement(new Paragraph(invoice.getBuyerName(), boldFont));
            buyerCell.addElement(new Paragraph("Delivery Address: " + invoice.getShippingAddress(), regularFont));
            buyerCell.addElement(new Paragraph("Destination: " + invoice.getDeliveryDistrict() + " - " + invoice.getDeliveryPincode() + " (State: " + invoice.getDeliveryStateCode() + ")", regularFont));
            buyerCell.addElement(new Paragraph("Phone: " + invoice.getBuyerPhone() + " | Email: " + invoice.getBuyerEmail(), regularFont));
            partyTable.addCell(buyerCell);

            doc.add(partyTable);
            doc.add(new Paragraph(" "));

            // Item Table with Distinct Tax Breakdown
            PdfPTable itemTable = new PdfPTable(10);
            itemTable.setWidthPercentage(100);
            itemTable.setWidths(new float[]{5f, 22f, 9f, 6f, 10f, 12f, 9f, 9f, 9f, 9f});

            addTableHeader(itemTable, "#");
            addTableHeader(itemTable, "Description");
            addTableHeader(itemTable, "HSN");
            addTableHeader(itemTable, "Qty");
            addTableHeader(itemTable, "Rate (₹)");
            addTableHeader(itemTable, "Taxable (₹)");
            addTableHeader(itemTable, "CGST (₹)");
            addTableHeader(itemTable, "SGST (₹)");
            addTableHeader(itemTable, "UTGST (₹)");
            addTableHeader(itemTable, "Total (₹)");

            int seq = 1;
            boolean hasIgst = invoice.getIgstTotal().compareTo(BigDecimal.ZERO) > 0;

            for (InvoiceDTO.InvoiceItemDTO item : invoice.getItems()) {
                addTableCell(itemTable, String.valueOf(seq++), Element.ALIGN_CENTER);
                addTableCell(itemTable, item.getProductName(), Element.ALIGN_LEFT);
                addTableCell(itemTable, item.getHsnCode(), Element.ALIGN_CENTER);
                addTableCell(itemTable, String.valueOf(item.getQuantity()), Element.ALIGN_CENTER);
                addTableCell(itemTable, item.getUnitPrice().setScale(2).toString(), Element.ALIGN_RIGHT);
                addTableCell(itemTable, item.getTaxableGross().setScale(2).toString(), Element.ALIGN_RIGHT);

                if (hasIgst) {
                    addTableCell(itemTable, "-", Element.ALIGN_CENTER);
                    addTableCell(itemTable, "-", Element.ALIGN_CENTER);
                    addTableCell(itemTable, "-", Element.ALIGN_CENTER);
                } else {
                    addTableCell(itemTable, item.getCgstAmount().compareTo(BigDecimal.ZERO) > 0 ? (item.getCgstAmount().setScale(2) + " (" + item.getCgstRate() + "%)") : "0.00", Element.ALIGN_RIGHT);
                    addTableCell(itemTable, item.getSgstAmount().compareTo(BigDecimal.ZERO) > 0 ? (item.getSgstAmount().setScale(2) + " (" + item.getSgstRate() + "%)") : "0.00", Element.ALIGN_RIGHT);
                    addTableCell(itemTable, item.getUtgstAmount().compareTo(BigDecimal.ZERO) > 0 ? (item.getUtgstAmount().setScale(2) + " (" + item.getUtgstRate() + "%)") : "0.00", Element.ALIGN_RIGHT);
                }
                addTableCell(itemTable, item.getLineTotal().setScale(2).toString(), Element.ALIGN_RIGHT);
            }

            doc.add(itemTable);
            doc.add(new Paragraph(" "));

            // Tax Summary Table & Final Amounts
            PdfPTable summaryTable = new PdfPTable(2);
            summaryTable.setWidthPercentage(100);
            summaryTable.setWidths(new float[]{55f, 45f});

            // Left notes
            PdfPCell notesCell = new PdfPCell();
            notesCell.setBorder(Rectangle.NO_BORDER);
            notesCell.addElement(new Paragraph("Statutory Tax Compliance Notes:", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, TEXT_DARK)));
            if (hasIgst) {
                notesCell.addElement(new Paragraph("• Interstate Supply: IGST applies under Section 5 of IGST Act, 2017.", FontFactory.getFont(FontFactory.HELVETICA, 8, TEXT_MUTED)));
                notesCell.addElement(new Paragraph("• Total Integrated Tax (IGST): ₹" + invoice.getIgstTotal().setScale(2), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, TEXT_DARK)));
            } else if (invoice.getUtgstTotal().compareTo(BigDecimal.ZERO) > 0) {
                notesCell.addElement(new Paragraph("• Intra-UT Supply: CGST + UTGST applies under Section 7 of UTGST Act, 2017.", FontFactory.getFont(FontFactory.HELVETICA, 8, TEXT_MUTED)));
                notesCell.addElement(new Paragraph("• Union Territory without legislature: UTGST charged in lieu of SGST.", FontFactory.getFont(FontFactory.HELVETICA, 8, TEXT_MUTED)));
            } else {
                notesCell.addElement(new Paragraph("• Intra-State Supply: CGST + SGST applies under State GST Act, 2017.", FontFactory.getFont(FontFactory.HELVETICA, 8, TEXT_MUTED)));
            }

            if (!invoice.getSettlementReceipts().isEmpty()) {
                notesCell.addElement(new Paragraph("\nPayment Receipts Recorded:", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, PRIMARY_GREEN)));
                for (OfflineSettlementReceiptDTO r : invoice.getSettlementReceipts()) {
                    notesCell.addElement(new Paragraph("• Receipt " + r.getReceiptNumber() + ": ₹" + BigDecimal.valueOf(r.getAmountPaidInPaise()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP) + " (" + r.getReferenceNote() + ")", FontFactory.getFont(FontFactory.HELVETICA, 8, TEXT_DARK)));
                }
            }
            summaryTable.addCell(notesCell);

            // Right Financial Summary
            PdfPTable finTable = new PdfPTable(2);
            finTable.setWidthPercentage(100);
            finTable.setWidths(new float[]{60f, 40f});

            addSummaryRow(finTable, "Taxable Subtotal:", "₹ " + invoice.getSubtotal().setScale(2));
            if (hasIgst) {
                addSummaryRow(finTable, "Total IGST:", "₹ " + invoice.getIgstTotal().setScale(2));
            } else {
                addSummaryRow(finTable, "Central Tax (CGST):", "₹ " + invoice.getCgstTotal().setScale(2));
                if (invoice.getUtgstTotal().compareTo(BigDecimal.ZERO) > 0) {
                    addSummaryRow(finTable, "Union Territory Tax (UTGST):", "₹ " + invoice.getUtgstTotal().setScale(2));
                } else {
                    addSummaryRow(finTable, "State Tax (SGST):", "₹ " + invoice.getSgstTotal().setScale(2));
                }
            }
            addSummaryRow(finTable, "Total Tax Amount:", "₹ " + invoice.getTotalTax().setScale(2));

            // Grand Total Highlight
            PdfPCell gtLabel = new PdfPCell(new Phrase("Grand Total:", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, PRIMARY_GREEN)));
            gtLabel.setPadding(6);
            gtLabel.setBackgroundColor(TABLE_HEADER_BG);
            gtLabel.setBorderColor(PRIMARY_GREEN);
            finTable.addCell(gtLabel);

            PdfPCell gtVal = new PdfPCell(new Phrase("₹ " + invoice.getGrandTotal().setScale(2), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, PRIMARY_GREEN)));
            gtVal.setHorizontalAlignment(Element.ALIGN_RIGHT);
            gtVal.setPadding(6);
            gtVal.setBackgroundColor(TABLE_HEADER_BG);
            gtVal.setBorderColor(PRIMARY_GREEN);
            finTable.addCell(gtVal);

            PdfPCell finCellWrapper = new PdfPCell(finTable);
            finCellWrapper.setBorder(Rectangle.NO_BORDER);
            summaryTable.addCell(finCellWrapper);

            doc.add(summaryTable);

            // Footer
            Paragraph footer = new Paragraph("\n\nThis is a system-generated electronic tax invoice authorized by PomeShield Marketplace.\nAll statutory taxes are computed and remitted per GST & UTGST statutory schedules.", FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, TEXT_MUTED));
            footer.setAlignment(Element.ALIGN_CENTER);
            doc.add(footer);

            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("Failed to generate invoice PDF for order ID {}: {}", orderId, e.getMessage(), e);
            throw new RuntimeException("Error rendering invoice PDF: " + e.getMessage(), e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generateReceiptPdf(Long orderId, String receiptNumber, String username) {
        User user = getUserByUsername(username);
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));

        authorizeOrderAccess(order, user);

        OrderSettlementReceipt receipt = receiptRepository.findByOrderId(order.getId()).stream()
                .filter(r -> r.getSettlementReference().equalsIgnoreCase(receiptNumber))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Receipt '" + receiptNumber + "' not found for order " + orderId));

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A5.rotate(), 36, 36, 36, 36);
            PdfWriter writer = PdfWriter.getInstance(doc, baos);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, PRIMARY_GREEN);
            Font regularFont = FontFactory.getFont(FontFactory.HELVETICA, 10, TEXT_DARK);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, TEXT_DARK);

            Paragraph pTitle = new Paragraph("OFFICIAL PAYMENT RECEIPT", titleFont);
            pTitle.setAlignment(Element.ALIGN_CENTER);
            doc.add(pTitle);

            Paragraph sub = new Paragraph("PomeShield Direct Settlement Acknowledgement\n\n", FontFactory.getFont(FontFactory.HELVETICA, 10, TEXT_MUTED));
            sub.setAlignment(Element.ALIGN_CENTER);
            doc.add(sub);

            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{40f, 60f});

            addReceiptRow(table, "Receipt Number:", receipt.getSettlementReference(), boldFont, regularFont);
            addReceiptRow(table, "Date & Time:", DATE_FORMATTER.format(receipt.getConfirmedAt()), boldFont, regularFont);
            addReceiptRow(table, "Order Reference:", order.getOrderNumber(), boldFont, regularFont);
            addReceiptRow(table, "Seller Name:", order.getSeller().getBusinessName(), boldFont, regularFont);
            addReceiptRow(table, "Seller GSTIN:", (order.getSeller().getGstin() != null ? order.getSeller().getGstin() : "N/A"), boldFont, regularFont);
            addReceiptRow(table, "Customer / Farmer:", order.getFarmerUser().getFullName(), boldFont, regularFont);
            addReceiptRow(table, "Settlement Method:", receipt.getSettlementType(), boldFont, regularFont);

            BigDecimal paidAmt = BigDecimal.valueOf(receipt.getAmountInPaise()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            addReceiptRow(table, "Amount Collected:", "₹ " + paidAmt.setScale(2), boldFont, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, PRIMARY_GREEN));
            addReceiptRow(table, "Order Status:", order.getPaymentStatus().name(), boldFont, regularFont);

            doc.add(table);

            Paragraph conf = new Paragraph("\nPayment verified and recorded directly into the ledger by: " + receipt.getConfirmedByUser().getFullName() + " (" + receipt.getConfirmedByUser().getUsername() + ")\nThis receipt is immutable financial evidence of settlement.", FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, TEXT_MUTED));
            conf.setAlignment(Element.ALIGN_CENTER);
            doc.add(conf);

            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("Failed to generate receipt PDF for receipt {}: {}", receiptNumber, e.getMessage(), e);
            throw new RuntimeException("Error rendering receipt PDF: " + e.getMessage(), e);
        }
    }

    private void addTableHeader(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, PRIMARY_GREEN)));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setBackgroundColor(TABLE_HEADER_BG);
        cell.setPadding(5);
        cell.setBorderColor(BORDER_GRAY);
        table.addCell(cell);
    }

    private void addTableCell(PdfPTable table, String text, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FontFactory.getFont(FontFactory.HELVETICA, 8, TEXT_DARK)));
        cell.setHorizontalAlignment(alignment);
        cell.setPadding(4);
        cell.setBorderColor(BORDER_GRAY);
        table.addCell(cell);
    }

    private void addSummaryRow(PdfPTable table, String label, String value) {
        PdfPCell lCell = new PdfPCell(new Phrase(label, FontFactory.getFont(FontFactory.HELVETICA, 9, TEXT_DARK)));
        lCell.setPadding(4);
        lCell.setBorder(Rectangle.NO_BORDER);
        table.addCell(lCell);

        PdfPCell vCell = new PdfPCell(new Phrase(value, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, TEXT_DARK)));
        vCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        vCell.setPadding(4);
        vCell.setBorder(Rectangle.NO_BORDER);
        table.addCell(vCell);
    }

    private void addReceiptRow(PdfPTable table, String label, String value, Font lFont, Font vFont) {
        PdfPCell lCell = new PdfPCell(new Phrase(label, lFont));
        lCell.setPadding(5);
        lCell.setBorderColor(BORDER_GRAY);
        table.addCell(lCell);

        PdfPCell vCell = new PdfPCell(new Phrase(value, vFont));
        vCell.setPadding(5);
        vCell.setBorderColor(BORDER_GRAY);
        table.addCell(vCell);
    }
}
