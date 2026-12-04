package com.hotel.chain.service;

import com.hotel.chain.entity.Booking;

/**
 * UC31 - Gửi email thông báo (Sub-UC dùng chung).
 *
 * <p>Được gọi tự động thông qua quan hệ {@code «include»} từ các Use Case nghiệp vụ chính:
 * UC01 (đăng ký tài khoản), UC04 (khôi phục mật khẩu), UC09 (đặt phòng trực tuyến),
 * UC14 (hủy đặt phòng).</p>
 *
 * <p>Các phương thức dưới đây chạy đồng bộ ở luồng gọi (chỉ chuẩn bị dữ liệu sự kiện), việc
 * dựng nội dung Thymeleaf và chuyển phát SMTP được đẩy sang luồng nền bất đồng bộ.</p>
 */
public interface EmailService {

    /** UC01 - Email xác nhận tài khoản kèm liên kết kích hoạt. */
    void sendConfirmationEmail(String toEmail, String fullName, String confirmationToken);

    /** UC04 - Email chứa mã OTP đặt lại mật khẩu. */
    void sendPasswordResetEmail(String toEmail, String fullName, String otp, long expiryMinutes);

    /**
     * UC25 - Email chứa liên kết đổi mật khẩu do Admin cấp cho tài khoản.
     * Người dùng mở liên kết và xác nhận bằng mật khẩu tạm đã được Admin thông báo.
     */
    void sendPasswordChangeEmail(String toEmail, String fullName, String resetToken, long expiryHours);

    /** UC09 - Email xác nhận đặt phòng thành công. */
    void sendBookingConfirmationEmail(Booking booking);

    /** UC14 - Email thông báo hủy đặt phòng kèm thông tin hoàn cọc. */
    void sendCancellationEmail(Booking booking, boolean refundEligible);
}
