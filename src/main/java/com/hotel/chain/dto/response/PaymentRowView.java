package com.hotel.chain.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

/**
 * Dữ liệu một dòng lịch sử giao dịch thanh toán trên trang tra cứu đơn đặt phòng BK04.
 */
@Getter
@AllArgsConstructor
public class PaymentRowView {
    private final String timeText;
    private final String typeLabel;
    private final String methodLabel;
    private final String transactionCode;
    private final String statusLabel;
    private final BigDecimal amount;
}
