package com.hotel.chain.entity.enums;

public enum BookingStatus {
    PENDING,       // Chờ xác nhận / thanh toán cọc
    CONFIRMED,     // Đã xác nhận thành công
    CHECKED_IN,    // Khách đã nhận phòng
    CHECKED_OUT,   // Khách đã trả phòng
    CANCELLED      // Đã hủy đặt phòng
}
