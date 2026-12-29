package com.hotel.chain.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

/**
 * UC29 / ADM05 - Dòng so sánh hiệu quả tài chính của từng chi nhánh trong chuỗi.
 */
@Getter
@Builder
public class BranchFinancialComparisonRowDTO {

    private final Long branchId;
    private final String branchCode;
    private final String branchName;
    private final String city;
    private final Integer starRating;
    private final int roomCount;

    private final BigDecimal roomRevenue;
    private final BigDecimal serviceRevenue;
    private final BigDecimal discountTotal;
    private final BigDecimal netRevenue;

    private final long completedBookings;
    private final double occupancyRate;
    private final double contributionPercent;
}
