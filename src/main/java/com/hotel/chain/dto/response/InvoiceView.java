package com.hotel.chain.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

/**
 * Dữ liệu hiển thị hóa đơn (chính thức hoặc tạm tính) trên trang tra cứu đơn đặt phòng BK04.
 */
@Getter
@AllArgsConstructor
public class InvoiceView {
    private final String invoiceNumber;
    private final String statusLabel;
    private final String issuedAtText;
    private final BigDecimal roomCharge;
    private final BigDecimal serviceCharge;
    private final BigDecimal discountAmount;
    private final BigDecimal serviceCreditApplied;
    private final BigDecimal totalAmount;
    private final BigDecimal depositDeducted;
    private final BigDecimal remainingAmount;
    private final boolean formalInvoice;
}
