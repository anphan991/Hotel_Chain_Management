package com.hotel.chain.service;

import com.hotel.chain.dto.request.CancelBookingRequest;
import com.hotel.chain.dto.request.CreatePayosUrlRequest;
import com.hotel.chain.dto.request.PayosWebhookPayload;
import com.hotel.chain.dto.response.BookingStatusResponseDTO;
import com.hotel.chain.dto.response.CancelBookingResponseDTO;
import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.dto.response.PayosPaymentResponseDTO;

import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Nghiệp vụ thanh toán tiền cọc PayOS, khóa cứng phòng 15 phút khi thanh toán,
 * xử lý Webhook HMAC-SHA256 và nhả phòng tự động khi hết hạn (UC10 / Task B2.2).
 */
public interface PaymentService {

    /**
     * Khởi tạo phiên thanh toán PayOS cho 1 hoặc nhiều đơn PENDING,
     * thực hiện khóa cứng phòng trong 15 phút kể từ thời điểm xác nhận chuyển sang thanh toán.
     */
    default PayosPaymentResponseDTO initiatePayosPayment(
        CreatePayosUrlRequest request,
        Long authenticatedAccountId
    ) {
        return initiatePayosPayment(request, authenticatedAccountId, Collections.emptySet());
    }

    PayosPaymentResponseDTO initiatePayosPayment(
        CreatePayosUrlRequest request,
        Long authenticatedAccountId,
        Set<String> allowedGuestBookingCodes
    );

    /**
     * Xử lý Webhook thanh toán từ PayOS (xác thực chữ ký HMAC-SHA256),
     * cập nhật Payment -> SUCCESS, Booking -> CONFIRMED, gửi email và WebSocket thông báo lễ tân.
     */
    boolean processPayosWebhook(PayosWebhookPayload payload);

    /**
     * Kiểm tra trạng thái thanh toán (kèm đồng bộ trạng thái với PayOS nếu đang live).
     */
    default BookingStatusResponseDTO checkAndSyncPaymentStatus(
        String bookingCode,
        Long orderCode,
        List<String> bookingCodes,
        Long authenticatedAccountId
    ) {
        return checkAndSyncPaymentStatus(
            bookingCode, orderCode, bookingCodes, authenticatedAccountId, false, Collections.emptySet()
        );
    }

    default BookingStatusResponseDTO checkAndSyncPaymentStatus(
        String bookingCode,
        Long orderCode,
        List<String> bookingCodes,
        Long authenticatedAccountId,
        boolean forceRemoteSync
    ) {
        return checkAndSyncPaymentStatus(
            bookingCode, orderCode, bookingCodes, authenticatedAccountId, forceRemoteSync, Collections.emptySet()
        );
    }

    BookingStatusResponseDTO checkAndSyncPaymentStatus(
        String bookingCode,
        Long orderCode,
        List<String> bookingCodes,
        Long authenticatedAccountId,
        boolean forceRemoteSync,
        Set<String> allowedGuestBookingCodes
    );

    /**
     * Lấy chuỗi dữ liệu VietQR đang hoạt động của phiên thanh toán (đã kiểm tra quyền sở hữu).
     */
    default String getActivePaymentQrPayload(
        String bookingCode,
        Long orderCode,
        List<String> bookingCodes,
        Long authenticatedAccountId
    ) {
        return getActivePaymentQrPayload(
            bookingCode, orderCode, bookingCodes, authenticatedAccountId, Collections.emptySet()
        );
    }

    String getActivePaymentQrPayload(
        String bookingCode,
        Long orderCode,
        List<String> bookingCodes,
        Long authenticatedAccountId,
        Set<String> allowedGuestBookingCodes
    );

    /**
     * Xác nhận mô phỏng thanh toán thành công khi chạy chế độ Sandbox (chưa có key thật trong .env).
     */
    default BookingStatusResponseDTO confirmSandboxPayment(
        String bookingCode,
        Long orderCode,
        List<String> bookingCodes
    ) {
        return confirmSandboxPayment(
            bookingCode, orderCode, bookingCodes, null, Collections.emptySet()
        );
    }

    BookingStatusResponseDTO confirmSandboxPayment(
        String bookingCode,
        Long orderCode,
        List<String> bookingCodes,
        Long authenticatedAccountId,
        Set<String> allowedGuestBookingCodes
    );

    /**
     * Giải phóng khóa cứng 15 phút khi khách chủ động quay lại Bước 1 để chỉnh sửa hoặc thêm phòng.
     */
    default void releasePaymentLockToStep1(
        String bookingCode,
        List<String> bookingCodes,
        Long authenticatedAccountId
    ) {
        releasePaymentLockToStep1(bookingCode, bookingCodes, authenticatedAccountId, Collections.emptySet());
    }

    void releasePaymentLockToStep1(
        String bookingCode,
        List<String> bookingCodes,
        Long authenticatedAccountId,
        Set<String> allowedGuestBookingCodes
    );

    /**
     * Tự động giải phóng khóa cứng và hủy các đơn đang giữ thanh toán quá 15 phút chưa hoàn tất giao dịch.
     */
    int expireOverduePaymentLocks();

    /**
     * Nạp chi tiết các đơn đã xác nhận cho màn hình đặt phòng thành công (BK03).
     */
    default List<OnlineBookingResponseDTO> getBookingsForSuccessPage(String bookingCode, List<String> bookingCodes) {
        return getBookingsForSuccessPage(bookingCode, bookingCodes, null, Collections.emptySet());
    }

    List<OnlineBookingResponseDTO> getBookingsForSuccessPage(
        String bookingCode,
        List<String> bookingCodes,
        Long authenticatedAccountId,
        Set<String> allowedGuestBookingCodes
    );

    /**
     * Khách hàng chủ động hủy đơn đặt phòng (PENDING hoặc CONFIRMED) theo chính sách 48 giờ (UC14).
     */
    CancelBookingResponseDTO cancelBookingByCustomer(
        String bookingCode,
        CancelBookingRequest request,
        Long authenticatedAccountId
    );
}
