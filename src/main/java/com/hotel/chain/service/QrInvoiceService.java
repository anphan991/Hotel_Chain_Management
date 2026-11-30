package com.hotel.chain.service;

import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.Payment;

import java.util.List;

/**
 * Dịch vụ tạo mã QR tra cứu đơn đặt phòng và xuất hóa đơn điện tử PDF (BK04 - Task B2.3).
 */
public interface QrInvoiceService {

    /**
     * Xây dựng đường dẫn tra cứu đơn công khai từ URL gốc, mã đơn và số điện thoại.
     */
    String buildLookupUrl(String baseUrl, String bookingCode, String phone);

    /**
     * Xây dựng đường dẫn tra cứu đơn công khai theo cấu hình app.base-url mặc định.
     */
    String buildDefaultLookupUrl(String bookingCode, String phone);

    /**
     * Sinh ảnh PNG chứa mã QR cho nội dung đầu vào.
     */
    byte[] generateQrPng(String content, int size);

    /**
     * Xuất tệp PDF hóa đơn điện tử và thông tin xác nhận lưu trú cho khách hàng.
     */
    byte[] generateBookingInvoicePdf(
        OnlineBookingResponseDTO booking,
        Invoice invoice,
        List<Payment> payments,
        String baseUrl
    );
}
