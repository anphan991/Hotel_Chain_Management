package com.hotel.chain.service.impl;

import com.hotel.chain.entity.Booking;
import com.hotel.chain.service.EmailService;
import com.hotel.chain.service.QrInvoiceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * UC31 - Chuẩn bị dữ liệu sự kiện rồi chuyển cho {@link AsyncEmailSender} xử lý ở luồng nền.
 *
 * <p>Dữ liệu được trích xuất từ entity ngay tại luồng gọi (đang mở session/transaction) nên
 * không gặp lỗi lazy-loading khi email được dựng ở luồng bất đồng bộ phía sau.</p>
 */
@Slf4j
@Service
public class EmailServiceImpl implements EmailService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final AsyncEmailSender asyncEmailSender;
    private final QrInvoiceService qrInvoiceService;
    private final String baseUrl;

    public EmailServiceImpl(
        AsyncEmailSender asyncEmailSender,
        QrInvoiceService qrInvoiceService,
        @Value("${app.base-url:http://localhost:8889}") String baseUrl
    ) {
        this.asyncEmailSender = asyncEmailSender;
        this.qrInvoiceService = qrInvoiceService;
        this.baseUrl = baseUrl;
    }

    @Override
    public void sendConfirmationEmail(String toEmail, String fullName, String confirmationToken) {
        Map<String, Object> context = new HashMap<>();
        context.put("fullName", fullName);
        context.put("confirmationUrl", baseUrl + "/confirm-account?token=" + confirmationToken);
        asyncEmailSender.send(toEmail,
            "Xác nhận tài khoản UTEHotel của bạn",
            "email/account-confirmation", context);
    }

    @Override
    public void sendPasswordResetEmail(String toEmail, String fullName, String otp, long expiryMinutes) {
        Map<String, Object> context = new HashMap<>();
        context.put("fullName", fullName);
        context.put("otp", otp);
        context.put("expiryMinutes", expiryMinutes);
        context.put("resetUrl", baseUrl + "/reset-password?otp=" + otp);
        asyncEmailSender.send(toEmail,
            "Mã xác thực khôi phục mật khẩu UTEHotel",
            "email/password-reset", context);
    }

    @Override
    public void sendPasswordChangeEmail(String toEmail, String fullName, String resetToken, long expiryHours) {
        Map<String, Object> context = new HashMap<>();
        context.put("fullName", fullName);
        context.put("expiryHours", expiryHours);
        context.put("changePasswordUrl", baseUrl + "/change-password?token=" + resetToken);
        asyncEmailSender.send(toEmail,
            "Yêu cầu đổi mật khẩu tài khoản UTEHotel",
            "email/password-change", context);
    }

    @Override
    public void sendBookingConfirmationEmail(Booking booking) {
        Map<String, Object> context = bookingContext(booking);
        String lookupUrl = (String) context.get("lookupUrl");
        Map<String, byte[]> inlineImages = Collections.emptyMap();
        try {
            byte[] qrBytes = qrInvoiceService.generateQrPng(lookupUrl, 180);
            if (qrBytes != null && qrBytes.length > 0) {
                context.put("hasLookupQr", true);
                inlineImages = Map.of("lookupQr", qrBytes);
            } else {
                context.put("hasLookupQr", false);
            }
        } catch (Exception ex) {
            log.warn("Không thể tạo mã QR đính kèm email cho đơn {}: {}", booking.getBookingCode(), ex.getMessage());
            context.put("hasLookupQr", false);
        }

        asyncEmailSender.send(
            emailOf(booking),
            "Xác nhận đặt phòng " + booking.getBookingCode() + " - UTEHotel",
            "email/booking-confirmed",
            context,
            inlineImages
        );
    }

    @Override
    public void sendCancellationEmail(Booking booking, boolean refundEligible) {
        Map<String, Object> context = bookingContext(booking);
        context.put("refundEligible", refundEligible);
        context.put("refundAmount", formatMoney(refundEligible ? booking.getDepositAmount() : null));
        asyncEmailSender.send(emailOf(booking),
            "Hủy đặt phòng " + booking.getBookingCode() + " - UTEHotel",
            "email/booking-cancelled", context);
    }

    private Map<String, Object> bookingContext(Booking booking) {
        Map<String, Object> context = new HashMap<>();
        String customerPhone = booking.getCustomer() != null ? booking.getCustomer().getPhone() : null;
        String lookupUrl = qrInvoiceService.buildDefaultLookupUrl(booking.getBookingCode(), customerPhone);

        context.put("bookingCode", booking.getBookingCode());
        context.put("customerName",
            booking.getCustomer() != null ? booking.getCustomer().getFullName() : "Quý khách");
        context.put("customerPhone", customerPhone != null ? customerPhone : "");

        if (booking.getBranch() != null) {
            context.put("branchName", booking.getBranch().getBranchName());
            context.put("branchAddress",
                booking.getBranch().getAddress() + ", " + booking.getBranch().getCity());
            context.put("branchPhone",
                booking.getBranch().getPhone() != null ? booking.getBranch().getPhone() : "1900 6868");
        } else {
            context.put("branchPhone", "1900 6868");
        }

        BigDecimal total = booking.getTotalAmount() != null ? booking.getTotalAmount() : BigDecimal.ZERO;
        BigDecimal deposit = booking.getDepositAmount() != null ? booking.getDepositAmount() : BigDecimal.ZERO;
        BigDecimal remaining = total.subtract(deposit).max(BigDecimal.ZERO);

        context.put("checkIn", formatDate(booking.getCheckInDate()));
        context.put("checkOut", formatDate(booking.getCheckOutDate()));
        context.put("nights", nightsBetween(booking.getCheckInDate(), booking.getCheckOutDate()));
        context.put("roomTypes", roomTypeNames(booking));
        context.put("roomNumbers", roomNumbers(booking));
        context.put("totalAmount", formatMoney(total));
        context.put("depositAmount", formatMoney(deposit));
        context.put("remainingAmount", formatMoney(remaining));
        context.put("lookupUrl", lookupUrl);
        context.put("homeUrl", baseUrl + "/rooms");
        return context;
    }

    private List<String> roomNumbers(Booking booking) {
        if (booking.getBookingDetails() == null) {
            return List.of();
        }
        return booking.getBookingDetails().stream()
            .filter(detail -> !"CANCELLED".equalsIgnoreCase(detail.getStatus()))
            .map(detail -> detail.getRoom() != null ? detail.getRoom().getRoomNumber() : null)
            .filter(num -> num != null && !num.isBlank())
            .distinct()
            .toList();
    }

    private List<String> roomTypeNames(Booking booking) {
        if (booking.getBookingDetails() == null) {
            return List.of();
        }
        return booking.getBookingDetails().stream()
            .filter(detail -> !"CANCELLED".equalsIgnoreCase(detail.getStatus()))
            .map(detail -> detail.getRoom() != null && detail.getRoom().getRoomType() != null
                ? detail.getRoom().getRoomType().getTypeName()
                : "Phòng")
            .distinct()
            .toList();
    }

    private String emailOf(Booking booking) {
        return booking.getCustomer() != null ? booking.getCustomer().getEmail() : null;
    }

    private long nightsBetween(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            return 0;
        }
        return ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    private String formatDate(LocalDate date) {
        return date != null ? DATE_FMT.format(date) : "";
    }

    private String formatMoney(BigDecimal amount) {
        BigDecimal value = amount != null ? amount : BigDecimal.ZERO;
        NumberFormat formatter = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"));
        formatter.setMaximumFractionDigits(0);
        return formatter.format(value) + " ₫";
    }
}
