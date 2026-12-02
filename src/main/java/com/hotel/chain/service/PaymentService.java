package com.hotel.chain.service;

import com.hotel.chain.dto.request.CancelBookingRequest;
import com.hotel.chain.dto.request.CreatePayosUrlRequest;
import com.hotel.chain.dto.request.PayosWebhookPayload;
import com.hotel.chain.dto.response.BookingStatusResponseDTO;
import com.hotel.chain.dto.response.CancelBookingResponseDTO;
import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.dto.response.PayosPaymentResponseDTO;

import java.util.List;

/**
 * Nghiệp vụ thanh toán tiền cọc PayOS, khóa cứng phòng 15 phút khi thanh toán,
 * xử lý Webhook HMAC-SHA256 và nhả phòng tự động khi hết hạn (UC10 / Task B2.2).
 */
public interface PaymentService {

    /**
     * Khởi tạo phiên thanh toán PayOS cho 1 hoặc nhiều đơn PENDING,
     * thực hiện khóa cứng phòng trong 15 phút kể từ thời điểm xác nhận chuyển sang thanh toán.
     */
    PayosPaymentResponseDTO initiatePayosPayment(CreatePayosUrlRequest request, Long authenticatedAccountId);

    /**
     * Xử lý Webhook thanh toán từ PayOS (xác thực chữ ký HMAC-SHA256),
     * cập nhật Payment -> SUCCESS, Booking -> CONFIRMED, gửi email và WebSocket thông báo lễ tân.
     */
    boolean processPayosWebhook(PayosWebhookPayload payload);

    /**
     * Kiểm tra trạng thái thanh toán (kèm đồng bộ trạng thái với PayOS nếu đang live).
     */
    BookingStatusResponseDTO checkAndSyncPaymentStatus(
        String bookingCode,
        Long orderCode,
        List<String> bookingCodes,
        Long authenticatedAccountId
    );

    /**
     * Kiểm tra trạng thái thanh toán với tùy chọn ép đồng bộ tức thì từ PayOS (dùng khi redirect từ cổng thanh toán về).
     */
    BookingStatusResponseDTO checkAndSyncPaymentStatus(
        String bookingCode,
        Long orderCode,
        List<String> bookingCodes,
        Long authenticatedAccountId,
        boolean forceRemoteSync
    );

    /**
     * Lấy chuỗi dữ liệu VietQR đang hoạt động của phiên thanh toán (đã kiểm tra quyền sở hữu).
     */
    String getActivePaymentQrPayload(
        String bookingCode,
        Long orderCode,
        List<String> bookingCodes,
        Long authenticatedAccountId
    );

    /**
     * Xác nhận mô phỏng thanh toán thành công khi chạy chế độ Sandbox (chưa có key thật trong .env).
     */
    BookingStatusResponseDTO confirmSandboxPayment(
        String bookingCode,
        Long orderCode,
        List<String> bookingCodes
    );

    /**
     * Giải phóng khóa cứng 15 phút khi khách chủ động quay lại Bước 1 để chỉnh sửa hoặc thêm phòng.
     */
    void releasePaymentLockToStep1(
        String bookingCode,
        List<String> bookingCodes,
        Long authenticatedAccountId
    );

    /**
     * Tự động giải phóng khóa cứng và hủy các đơn đang giữ thanh toán quá 15 phút chưa hoàn tất giao dịch.
     */
    int expireOverduePaymentLocks();

    /**
     * Nạp chi tiết các đơn đã xác nhận cho màn hình đặt phòng thành công (BK03).
     */
    List<OnlineBookingResponseDTO> getBookingsForSuccessPage(String bookingCode, List<String> bookingCodes);

    /**
     * Khách hàng chủ động hủy đơn đặt phòng (PENDING hoặc CONFIRMED) theo chính sách 48 giờ (UC14).
     */
    CancelBookingResponseDTO cancelBookingByCustomer(
        String bookingCode,
        CancelBookingRequest request,
        Long authenticatedAccountId
    );
}
