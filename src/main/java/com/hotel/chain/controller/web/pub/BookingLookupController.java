package com.hotel.chain.controller.web.pub;

import com.hotel.chain.controller.web.InvoicePdfHttpSupport;
import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.Payment;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.repository.PaymentRepository;
import com.hotel.chain.service.I18nTextService;
import com.hotel.chain.service.OnlineBookingService;
import com.hotel.chain.service.QrInvoiceService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

/**
 * Trang tra cứu đơn đặt phòng công khai, mã QR và tải hóa đơn PDF (BK04 - Task B2.3).
 * Hỗ trợ cả /lookup và alias /booking/lookup.
 */
@Controller
@RequestMapping({"/lookup", "/booking/lookup"})
public class BookingLookupController {

    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final OnlineBookingService onlineBookingService;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final QrInvoiceService qrInvoiceService;
    private final I18nTextService i18nTextService;

    public BookingLookupController(
        OnlineBookingService onlineBookingService,
        InvoiceRepository invoiceRepository,
        PaymentRepository paymentRepository,
        QrInvoiceService qrInvoiceService,
        I18nTextService i18nTextService
    ) {
        this.onlineBookingService = onlineBookingService;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.qrInvoiceService = qrInvoiceService;
        this.i18nTextService = i18nTextService;
    }

    @GetMapping
    public String lookupPage(
        @RequestParam(required = false) String bookingCode,
        @RequestParam(required = false) String phone,
        HttpServletRequest request,
        Model model
    ) {
        boolean en = i18nTextService.isEn();
        String trimmedCode = bookingCode != null ? bookingCode.trim() : "";
        String trimmedPhone = phone != null ? phone.trim() : "";
        String lookupBasePath = resolveLookupBasePath(request);

        model.addAttribute("pageTitle", en ? "Invoice Lookup - UTEHotel Collection" : "Tra cứu hóa đơn - UTEHotel Collection");
        model.addAttribute("bookingCodeQuery", trimmedCode);
        model.addAttribute("phoneQuery", trimmedPhone);
        model.addAttribute("lookupBasePath", lookupBasePath);

        boolean hasSearchInput = bookingCode != null || phone != null;
        if (!hasSearchInput || (trimmedCode.isEmpty() && trimmedPhone.isEmpty())) {
            return "public/lookup";
        }

        if (!StringUtils.hasText(trimmedCode) || !StringUtils.hasText(trimmedPhone)) {
            model.addAttribute("lookupError",
                en ? "Please enter both your booking code and contact phone number."
                    : "Vui lòng nhập đầy đủ cả mã đặt phòng và số điện thoại liên hệ.");
            return "public/lookup";
        }

        try {
            OnlineBookingResponseDTO booking = onlineBookingService.lookupBookingByCodeAndPhone(trimmedCode, trimmedPhone);
            Invoice invoice = invoiceRepository.findByBookingId(booking.getBookingId()).orElse(null);
            List<Payment> payments = invoice != null
                ? paymentRepository.findByInvoiceIdOrderByPaymentTimeDesc(invoice.getId())
                : Collections.emptyList();

            InvoiceView invoiceView = buildInvoiceView(booking, invoice, en);
            List<PaymentRowView> paymentRows = payments.stream()
                .map(p -> toPaymentRow(p, en))
                .toList();

            String resolvedBaseUrl = InvoicePdfHttpSupport.resolveBaseUrl(request);
            String lookupUrl = qrInvoiceService.buildLookupUrl(
                resolvedBaseUrl,
                booking.getBookingCode(),
                booking.getCustomerPhone()
            );

            model.addAttribute("booking", booking);
            model.addAttribute("invoice", invoice);
            model.addAttribute("invoiceView", invoiceView);
            model.addAttribute("paymentRows", paymentRows);
            model.addAttribute("lookupUrl", lookupUrl);
            model.addAttribute("qrImageUrl", buildEndpointUrl(lookupBasePath + "/qr", booking.getBookingCode(), booking.getCustomerPhone()));
            model.addAttribute("invoiceDownloadUrl", buildEndpointUrl(lookupBasePath + "/invoice", booking.getBookingCode(), booking.getCustomerPhone()));
        } catch (ResourceNotFoundException | IllegalArgumentException ex) {
            model.addAttribute("lookupError", ex.getMessage());
        }

        return "public/lookup";
    }

    @GetMapping("/qr")
    public ResponseEntity<byte[]> qrCodeImage(
        @RequestParam(required = false) String bookingCode,
        @RequestParam(required = false) String phone,
        HttpServletRequest request
    ) {
        try {
            OnlineBookingResponseDTO booking = onlineBookingService.lookupBookingByCodeAndPhone(bookingCode, phone);
            String lookupUrl = qrInvoiceService.buildLookupUrl(
                InvoicePdfHttpSupport.resolveBaseUrl(request),
                booking.getBookingCode(),
                booking.getCustomerPhone()
            );
            byte[] pngBytes = qrInvoiceService.generateQrPng(lookupUrl, 240);
            return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noStore())
                .body(pngBytes);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().build();
        } catch (ResourceNotFoundException ex) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/invoice")
    public ResponseEntity<byte[]> downloadInvoicePdf(
        @RequestParam(required = false) String bookingCode,
        @RequestParam(required = false) String phone,
        HttpServletRequest request
    ) {
        try {
            OnlineBookingResponseDTO booking = onlineBookingService.lookupBookingByCodeAndPhone(bookingCode, phone);
            return InvoicePdfHttpSupport.buildInvoicePdfResponse(
                booking, invoiceRepository, paymentRepository, qrInvoiceService, request
            );
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().build();
        } catch (ResourceNotFoundException ex) {
            return ResponseEntity.notFound().build();
        }
    }

    private InvoiceView buildInvoiceView(OnlineBookingResponseDTO booking, Invoice invoice, boolean en) {
        if (invoice != null) {
            return new InvoiceView(
                invoice.getInvoiceNumber(),
                i18nTextService.invoiceStatus(invoice.getStatus(), en),
                invoice.getIssuedAt() != null ? DATE_TIME_FMT.format(invoice.getIssuedAt()) : "-",
                safeAmount(invoice.getRoomCharge()),
                safeAmount(invoice.getServiceCharge()),
                safeAmount(invoice.getDiscountAmount()),
                safeAmount(invoice.getServiceCreditApplied()),
                safeAmount(invoice.getTotalAmount()),
                safeAmount(invoice.getDepositDeducted()),
                safeAmount(invoice.getRemainingAmount()),
                true
            );
        }

        BigDecimal total = safeAmount(booking.getTotalAmount());
        BigDecimal prepaid = safeAmount(booking.getDepositAmount());
        BigDecimal remaining = total.subtract(prepaid).max(BigDecimal.ZERO);
        String issued = booking.getCreatedAt() != null ? DATE_TIME_FMT.format(booking.getCreatedAt()) : "-";
        return new InvoiceView(
            "BK-" + booking.getBookingCode(),
            i18nTextService.provisionalInvoiceStatus(en),
            issued,
            total,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            total,
            prepaid,
            remaining,
            false
        );
    }

    private PaymentRowView toPaymentRow(Payment payment, boolean en) {
        return new PaymentRowView(
            payment.getPaymentTime() != null ? DATE_TIME_FMT.format(payment.getPaymentTime()) : "-",
            i18nTextService.transactionType(payment.getTransactionType(), en),
            i18nTextService.paymentMethod(payment.getPaymentMethod(), en),
            formatDisplayTxCode(payment.getTransactionCode()),
            i18nTextService.paymentStatus(payment.getPaymentStatus(), en),
            safeAmount(payment.getAmount())
        );
    }

    private String formatDisplayTxCode(String rawCode) {
        if (!StringUtils.hasText(rawCode)) {
            return "-";
        }
        String trimmed = rawCode.trim();
        if (trimmed.startsWith("PAYOS-")) {
            return "VQR-" + trimmed.substring(6);
        }
        return trimmed;
    }

    private String resolveLookupBasePath(HttpServletRequest request) {
        if (request != null && request.getRequestURI() != null && request.getRequestURI().startsWith("/booking/lookup")) {
            return "/booking/lookup";
        }
        return "/lookup";
    }

    private String buildEndpointUrl(String path, String bookingCode, String phone) {
        return path
            + "?bookingCode=" + URLEncoder.encode(bookingCode.trim(), StandardCharsets.UTF_8)
            + "&phone=" + URLEncoder.encode(phone.trim(), StandardCharsets.UTF_8);
    }

    private BigDecimal safeAmount(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    @Getter
    @AllArgsConstructor
    public static class InvoiceView {
        private final String invoiceNumber;
        private final String statusLabel;
        private final String issuedAtText;
        private final BigDecimal roomCharge;
        private final BigDecimal serviceCharge;
        private final BigDecimal discountAmount;
        private final BigDecimal serviceCreditApplied;
        private final BigDecimal totalAmount;
        private final BigDecimal depositDeducted;
        private final BigDecimal remainingAmount;
        private final boolean formalInvoice;
    }

    @Getter
    @AllArgsConstructor
    public static class PaymentRowView {
        private final String timeText;
        private final String typeLabel;
        private final String methodLabel;
        private final String transactionCode;
        private final String statusLabel;
        private final BigDecimal amount;
    }
}
