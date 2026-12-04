package com.hotel.chain.service.impl;

import com.hotel.chain.entity.Booking;
import com.hotel.chain.service.EmailService;
import com.hotel.chain.service.I18nTextService;
import com.hotel.chain.service.QrInvoiceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
    private final I18nTextService i18nTextService;
    private final String baseUrl;

    public EmailServiceImpl(
        AsyncEmailSender asyncEmailSender,
        QrInvoiceService qrInvoiceService,
        I18nTextService i18nTextService,
        @Value("${app.base-url:http://localhost:8889}") String baseUrl
    ) {
        this.asyncEmailSender = asyncEmailSender;
        this.qrInvoiceService = qrInvoiceService;
        this.i18nTextService = i18nTextService;
        this.baseUrl = baseUrl;
    }

    @Override
    public void sendConfirmationEmail(String toEmail, String fullName, String confirmationToken) {
        Locale locale = LocaleContextHolder.getLocale();
        boolean en = i18nTextService.isEn(locale);
        Map<String, Object> context = new HashMap<>();
        context.put("isEn", en);
        context.put("fullName", fullName);
        context.put("confirmationUrl", baseUrl + "/confirm-account?token=" + confirmationToken + (en ? "&lang=en" : ""));
        asyncEmailSender.send(
            toEmail,
            en ? "Confirm Your UTEHotel Account" : "Xác nhận tài khoản UTEHotel của bạn",
            "email/account-confirmation",
            context,
            locale
        );
    }

    @Override
    public void sendPasswordResetEmail(String toEmail, String fullName, String otp, long expiryMinutes) {
        Locale locale = LocaleContextHolder.getLocale();
        boolean en = i18nTextService.isEn(locale);
        Map<String, Object> context = new HashMap<>();
        context.put("isEn", en);
        context.put("fullName", fullName);
        context.put("otp", otp);
        context.put("expiryMinutes", expiryMinutes);
        String encodedEmail = toEmail != null ? URLEncoder.encode(toEmail.trim(), StandardCharsets.UTF_8) : "";
        context.put("resetUrl",
            baseUrl + "/reset-password?email=" + encodedEmail + "&otp=" + otp + (en ? "&lang=en" : ""));
        asyncEmailSender.send(
            toEmail,
            en ? "UTEHotel Password Reset Verification Code" : "Mã xác thực khôi phục mật khẩu UTEHotel",
            "email/password-reset",
            context,
            locale
        );
    }

    @Override
    public void sendPasswordChangeEmail(String toEmail, String fullName, String resetToken, long expiryHours) {
        Locale locale = LocaleContextHolder.getLocale();
        boolean en = i18nTextService.isEn(locale);
        Map<String, Object> context = new HashMap<>();
        context.put("isEn", en);
        context.put("fullName", fullName);
        context.put("expiryHours", expiryHours);
        context.put("changePasswordUrl", baseUrl + "/change-password?token=" + resetToken + (en ? "&lang=en" : ""));
        asyncEmailSender.send(
            toEmail,
            en ? "UTEHotel Password Change Request" : "Yêu cầu đổi mật khẩu tài khoản UTEHotel",
            "email/password-change",
            context,
            locale
        );
    }

    @Override
    public void sendBookingConfirmationEmail(Booking booking) {
        Locale locale = LocaleContextHolder.getLocale();
        boolean en = i18nTextService.isEn(locale);
        Map<String, Object> context = bookingContext(booking, en);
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
            (en ? "Booking Confirmation " : "Xác nhận đặt phòng ") + booking.getBookingCode() + " - UTEHotel",
            "email/booking-confirmed",
            context,
            inlineImages,
            locale
        );
    }

    @Override
    public void sendCancellationEmail(Booking booking, boolean refundEligible) {
        Locale locale = LocaleContextHolder.getLocale();
        boolean en = i18nTextService.isEn(locale);
        Map<String, Object> context = bookingContext(booking, en);
        context.put("refundEligible", refundEligible);
        context.put("refundAmount", formatMoney(refundEligible ? booking.getDepositAmount() : null, en));
        asyncEmailSender.send(
            emailOf(booking),
            (en ? "Booking Cancellation " : "Hủy đặt phòng ") + booking.getBookingCode() + " - UTEHotel",
            "email/booking-cancelled",
            context,
            locale
        );
    }

    private Map<String, Object> bookingContext(Booking booking, boolean en) {
        Map<String, Object> context = new HashMap<>();
        String customerPhone = booking.getCustomer() != null ? booking.getCustomer().getPhone() : null;
        String lookupUrl = qrInvoiceService.buildDefaultLookupUrl(booking.getBookingCode(), customerPhone);
        if (en && lookupUrl != null && !lookupUrl.contains("lang=")) {
            lookupUrl = lookupUrl + (lookupUrl.contains("?") ? "&lang=en" : "?lang=en");
        }

        context.put("isEn", en);
        context.put("bookingCode", booking.getBookingCode());
        context.put("customerName",
            booking.getCustomer() != null ? booking.getCustomer().getFullName() : (en ? "Valued Guest" : "Quý khách"));
        context.put("customerPhone", customerPhone != null ? customerPhone : "");

        if (booking.getBranch() != null) {
            context.put("branchName", i18nTextService.branchName(booking.getBranch().getBranchName(), en));
            context.put("branchAddress",
                i18nTextService.branchAddress(booking.getBranch().getAddress(), booking.getBranch().getCity(), en));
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
        context.put("roomTypes", roomTypeNames(booking, en));
        context.put("roomNumbers", roomNumbers(booking));
        context.put("totalAmount", formatMoney(total, en));
        context.put("depositAmount", formatMoney(deposit, en));
        context.put("remainingAmount", formatMoney(remaining, en));
        context.put("lookupUrl", lookupUrl);
        context.put("homeUrl", baseUrl + (en ? "/rooms?lang=en" : "/rooms"));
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

    private List<String> roomTypeNames(Booking booking, boolean en) {
        if (booking.getBookingDetails() == null) {
            return List.of();
        }
        return booking.getBookingDetails().stream()
            .filter(detail -> !"CANCELLED".equalsIgnoreCase(detail.getStatus()))
            .map(detail -> detail.getRoom() != null && detail.getRoom().getRoomType() != null
                ? i18nTextService.roomName(detail.getRoom().getRoomType().getTypeName(), en)
                : (en ? "Room" : "Phòng"))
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

    private String formatMoney(BigDecimal amount, boolean en) {
        BigDecimal value = amount != null ? amount : BigDecimal.ZERO;
        NumberFormat formatter = NumberFormat.getInstance(en ? Locale.US : Locale.forLanguageTag("vi-VN"));
        formatter.setMaximumFractionDigits(0);
        return formatter.format(value) + (en ? " VND" : " ₫");
    }
}
