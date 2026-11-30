package com.hotel.chain.dto.response;

import com.hotel.chain.entity.enums.BookingStatus;
import lombok.*;

import java.math.BigDecimal;

/**
 * Kết quả hủy đơn đặt phòng trực tuyến (kèm thông tin đủ điều kiện hoàn khoản thanh toán trước theo mốc 48h).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CancelBookingResponseDTO {
    private String bookingCode;
    private BookingStatus status;
    private String statusLabel;
    private boolean refundEligible;
    private BigDecimal refundAmount;
    private int pointsRefunded;
    private String message;
}
