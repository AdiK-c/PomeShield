package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.InvoiceDTO;

public interface InvoiceService {

    InvoiceDTO getInvoice(Long orderId, String username);

    byte[] generateInvoicePdf(Long orderId, String username);

    byte[] generateReceiptPdf(Long orderId, String receiptNumber, String username);
}
