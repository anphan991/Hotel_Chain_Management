package com.hotel.chain.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * UC29 / ADM05 - Báo cáo tài chính tổng hợp toàn chuỗi và so sánh đa chi nhánh.
 */
@Getter
@Builder
public class ChainFinancialReportDTO {

    private final String periodType;
    private final String periodLabel;
    private final LocalDate fromDate;
    private final LocalDate toDate;
    private final Integer month;
    private final Integer year;
    private final Integer quarter;

    private final BigDecimal totalRoomRevenue;
    private final BigDecimal totalServiceRevenue;
    private final BigDecimal totalDiscount;
    private final BigDecimal totalNetRevenue;

    private final long totalCompletedBookings;
    private final double averageOccupancyRate;
    private final List<BranchFinancialComparisonRowDTO> rows;
}
