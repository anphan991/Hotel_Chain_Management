package com.hotel.chain.repository.projection;

import java.math.BigDecimal;

/**
 * Projection phục vụ tổng hợp báo cáo tài chính đa chi nhánh trên hóa đơn đã tất toán.
 */
public interface InvoiceComparisonProjection {

    BigDecimal getRoomCharge();

    BigDecimal getServiceCharge();

    BigDecimal getDiscountAmount();

    BigDecimal getServiceCreditApplied();

    BigDecimal getTotalAmount();
}
