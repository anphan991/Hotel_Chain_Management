package com.hotel.chain.controller.web;

import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.Payment;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.repository.PaymentRepository;
import com.hotel.chain.service.QrInvoiceService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/**
 * Helper dùng chung để kết xuất hóa đơn điện tử PDF và đường dẫn base URL cho Web Controllers.
 */
public final class InvoicePdfHttpSupport {

    private InvoicePdfHttpSupport() {
    }

    public static ResponseEntity<byte[]> buildInvoicePdfResponse(
        OnlineBookingResponseDTO booking,
        InvoiceRepository invoiceRepository,
        PaymentRepository paymentRepository,
        QrInvoiceService qrInvoiceService,
        HttpServletRequest request
    ) {
        Invoice invoice = invoiceRepository.findByBookingId(booking.getBookingId()).orElse(null);
        List<Payment> payments = invoice != null
            ? paymentRepository.findByInvoiceIdOrderByPaymentTimeDesc(invoice.getId())
            : Collections.emptyList();

        byte[] pdfBytes = qrInvoiceService.generateBookingInvoicePdf(
            booking,
            invoice,
            payments,
            resolveBaseUrl(request)
        );
        String safeCode = booking.getBookingCode() != null
            ? booking.getBookingCode().replaceAll("[^A-Za-z0-9_-]", "")
            : "Booking";
        String filename = "HoaDon-" + safeCode + ".pdf";
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(
                HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(filename, StandardCharsets.UTF_8).build().toString()
            )
            .cacheControl(CacheControl.noStore())
            .body(pdfBytes);
    }

    public static String resolveBaseUrl(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        try {
            return ServletUriComponentsBuilder.fromContextPath(request).build().toUriString();
        } catch (Exception ignored) {
            return null;
        }
    }
}
