package com.hotel.chain.service.impl;

import com.hotel.chain.entity.Booking;
import com.hotel.chain.service.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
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

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final AsyncEmailSender asyncEmailSender;
    private final String baseUrl;

    public EmailServiceImpl(
        AsyncEmailSender asyncEmailSender,
        @Value("${app.base-url:http://localhost:8080}") String baseUrl
    ) {
        this.asyncEmailSender = asyncEmailSender;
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
    public void sendBookingConfirmationEmail(Booking booking) {
        asyncEmailSender.send(emailOf(booking),
            "Xác nhận đặt phòng " + booking.getBookingCode() + " - UTEHotel",
            "email/booking-confirmed", bookingContext(booking));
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
        context.put("bookingCode", booking.getBookingCode());
        context.put("customerName",
            booking.getCustomer() != null ? booking.getCustomer().getFullName() : "Quý khách");

        if (booking.getBranch() != null) {
            context.put("branchName", booking.getBranch().getBranchName());
            context.put("branchAddress",
                booking.getBranch().getAddress() + ", " + booking.getBranch().getCity());
        }

        context.put("checkIn", formatDate(booking.getCheckInDate()));
        context.put("checkOut", formatDate(booking.getCheckOutDate()));
        context.put("nights", nightsBetween(booking.getCheckInDate(), booking.getCheckOutDate()));
        context.put("roomTypes", roomTypeNames(booking));
        context.put("totalAmount", formatMoney(booking.getTotalAmount()));
        context.put("depositAmount", formatMoney(booking.getDepositAmount()));
        context.put("homeUrl", baseUrl + "/rooms");
        return context;
    }

    private List<String> roomTypeNames(Booking booking) {
        if (booking.getBookingDetails() == null) {
            return List.of();
        }
        return booking.getBookingDetails().stream()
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
