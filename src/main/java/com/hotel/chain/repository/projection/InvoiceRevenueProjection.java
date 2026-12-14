package com.hotel.chain.repository.projection;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Dòng doanh thu đã ghi nhận của một hóa đơn đã tất toán.
 * Thời điểm ghi nhận ưu tiên {@code closedAt} (lúc check-out), fallback {@code issuedAt}.
 */
public interface InvoiceRevenueProjection {

    LocalDateTime getRecognizedAt();

    BigDecimal getRoomCharge();

    BigDecimal getServiceCharge();
}
