package com.hotel.chain.controller.web.pub;

import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.Payment;
import com.hotel.chain.entity.enums.InvoiceStatus;
import com.hotel.chain.entity.enums.PaymentMethod;
import com.hotel.chain.entity.enums.PaymentStatus;
import com.hotel.chain.entity.enums.TransactionType;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.repository.PaymentRepository;
import com.hotel.chain.service.OnlineBookingService;
import com.hotel.chain.service.QrInvoiceService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

/**
 * Trang tra cứu đơn đặt phòng công khai, mã QR và tải hóa đơn PDF (BK04 - Task B2.3).
 */
@Controller
@RequestMapping("/lookup")
public class BookingLookupController {

    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private final OnlineBookingService onlineBookingService;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final QrInvoiceService qrInvoiceService;

    public BookingLookupController(
        OnlineBookingService onlineBookingService,
        InvoiceRepository invoiceRepository,
        PaymentRepository paymentRepository,
        QrInvoiceService qrInvoiceService
    ) {
        this.onlineBookingService = onlineBookingService;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.qrInvoiceService = qrInvoiceService;
    }

    @GetMapping
    public String lookupPage(
        @RequestParam(required = false) String bookingCode,
        @RequestParam(required = false) String phone,
        HttpServletRequest request,
        Model model
    ) {
        String trimmedCode = bookingCode != null ? bookingCode.trim() : "";
        String trimmedPhone = phone != null ? phone.trim() : "";

        model.addAttribute("pageTitle", "Tra cứu hóa đơn - UTEHotel Collection");
        model.addAttribute("bookingCodeQuery", trimmedCode);
        model.addAttribute("phoneQuery", trimmedPhone);

        boolean hasSearchInput = bookingCode != null || phone != null;
        if (!hasSearchInput || (trimmedCode.isEmpty() && trimmedPhone.isEmpty())) {
            return "public/lookup";
        }

        if (!StringUtils.hasText(trimmedCode) || !StringUtils.hasText(trimmedPhone)) {
            model.addAttribute("lookupError", "Vui lòng nhập đầy đủ cả mã đặt phòng và số điện thoại liên hệ.");
            return "public/lookup";
        }

        try {
            OnlineBookingResponseDTO booking = onlineBookingService.lookupBookingByCodeAndPhone(trimmedCode, trimmedPhone);
            Invoice invoice = invoiceRepository.findByBookingId(booking.getBookingId()).orElse(null);
            List<Payment> payments = invoice != null
                ? paymentRepository.findByInvoiceIdOrderByPaymentTimeDesc(invoice.getId())
                : Collections.emptyList();

            InvoiceView invoiceView = buildInvoiceView(booking, invoice);
            List<PaymentRowView> paymentRows = payments.stream()
                .map(this::toPaymentRow)
                .toList();

            String resolvedBaseUrl = resolveBaseUrl(request);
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
            model.addAttribute("qrImageUrl", buildEndpointUrl("/lookup/qr", booking.getBookingCode(), booking.getCustomerPhone()));
            model.addAttribute("invoiceDownloadUrl", buildEndpointUrl("/lookup/invoice", booking.getBookingCode(), booking.getCustomerPhone()));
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
                resolveBaseUrl(request),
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
            String safeCode = booking.getBookingCode().replaceAll("[^A-Za-z0-9_-]", "");
            String filename = "HoaDon-" + safeCode + ".pdf";
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                    HttpHeaders.CONTENT_DISPOSITION,
                    ContentDisposition.attachment().filename(filename).build().toString()
                )
                .cacheControl(CacheControl.noStore())
                .body(pdfBytes);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().build();
        } catch (ResourceNotFoundException ex) {
            return ResponseEntity.notFound().build();
        }
    }

    private InvoiceView buildInvoiceView(OnlineBookingResponseDTO booking, Invoice invoice) {
        if (invoice != null) {
            return new InvoiceView(
                invoice.getInvoiceNumber(),
                resolveInvoiceStatusLabel(invoice.getStatus()),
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
            "Tạm tính theo đơn đặt phòng",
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

    private PaymentRowView toPaymentRow(Payment payment) {
        return new PaymentRowView(
            payment.getPaymentTime() != null ? DATE_TIME_FMT.format(payment.getPaymentTime()) : "-",
            resolveTransactionTypeLabel(payment.getTransactionType()),
            resolvePaymentMethodLabel(payment.getPaymentMethod()),
            formatDisplayTxCode(payment.getTransactionCode()),
            resolvePaymentStatusLabel(payment.getPaymentStatus()),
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

    private String resolveBaseUrl(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        try {
            return ServletUriComponentsBuilder.fromContextPath(request).build().toUriString();
        } catch (Exception ignored) {
            return null;
        }
    }

    private String buildEndpointUrl(String path, String bookingCode, String phone) {
        return path
            + "?bookingCode=" + URLEncoder.encode(bookingCode.trim(), StandardCharsets.UTF_8)
            + "&phone=" + URLEncoder.encode(phone.trim(), StandardCharsets.UTF_8);
    }

    private BigDecimal safeAmount(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private String resolveInvoiceStatusLabel(InvoiceStatus status) {
        if (status == null) {
            return "Chưa phát hành";
        }
        return switch (status) {
            case UNPAID -> "Chưa thanh toán";
            case PARTIALLY_PAID -> "Đã thanh toán một phần";
            case PAID -> "Đã thanh toán đầy đủ";
            case CANCELLED -> "Đã hủy";
        };
    }

    private String resolveTransactionTypeLabel(TransactionType type) {
        if (type == null) {
            return "-";
        }
        return switch (type) {
            case DEPOSIT -> "Thanh toán trước";
            case FINAL_PAYMENT -> "Quyết toán trả phòng";
            case REFUND -> "Hoàn khoản";
        };
    }

    private String resolvePaymentMethodLabel(PaymentMethod method) {
        if (method == null) {
            return "-";
        }
        return switch (method) {
            case CASH -> "Tiền mặt";
            case BANK_TRANSFER -> "Chuyển khoản";
            case CREDIT_CARD -> "Thẻ tín dụng";
            case PAYOS -> "VietQR";
        };
    }

    private String resolvePaymentStatusLabel(PaymentStatus status) {
        if (status == null) {
            return "-";
        }
        return switch (status) {
            case SUCCESS -> "Thành công";
            case FAILED -> "Thất bại";
            case PENDING -> "Đang xử lý";
        };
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
