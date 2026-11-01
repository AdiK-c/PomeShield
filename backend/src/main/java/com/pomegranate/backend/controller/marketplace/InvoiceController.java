package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.dto.marketplace.InvoiceDTO;
import com.pomegranate.backend.service.marketplace.InvoiceService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Controller providing alias compatibility endpoints for invoices under /api/v1/invoices.
 * Canonical REST endpoints are located under /api/v1/orders/{id}/invoice and /api/v1/orders/{id}/invoice/pdf.
 */
@RestController
@RequestMapping("/api/v1/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<InvoiceDTO> getOrderInvoice(
            @PathVariable("orderId") Long orderId,
            Authentication authentication) {
        InvoiceDTO invoice = invoiceService.getInvoice(orderId, authentication.getName());
        return ResponseEntity.ok(invoice);
    }

    @GetMapping("/order/{orderId}/pdf")
    public ResponseEntity<byte[]> downloadInvoicePdf(
            @PathVariable("orderId") Long orderId,
            Authentication authentication) {
        byte[] pdfBytes = invoiceService.generateInvoicePdf(orderId, authentication.getName());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.inline().filename("Invoice-" + orderId + ".pdf").build());
        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }
}
