package com.hotel.chain.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
public class BranchReportResponseDTO {

    private final Long branchId;
    private final String branchName;
    private final int month;
    private final int year;

    private final BigDecimal totalRoomRevenue;
    private final BigDecimal totalServiceRevenue;
    private final BigDecimal totalRevenue;
    private final long paidInvoiceCount;

    private final double occupancyRate;
    private final long roomNightsAvailable;
    private final long roomNightsOccupied;

    private final List<DailyRevenuePoint> dailyRevenue;
    private final List<RevenueShare> revenueBreakdown;
    private final List<RoomTypeOccupancy> occupancyByRoomType;

    @Getter
    @Builder
    public static class DailyRevenuePoint {
        private final LocalDate date;
        private final BigDecimal roomRevenue;
        private final BigDecimal serviceRevenue;
        private final BigDecimal totalRevenue;
    }

    @Getter
    @Builder
    public static class RevenueShare {
        private final String label;
        private final BigDecimal amount;
        private final double percentage;
    }

    @Getter
    @Builder
    public static class RoomTypeOccupancy {
        private final Long roomTypeId;
        private final String roomTypeName;
        private final long totalRooms;
        private final long roomNightsAvailable;
        private final long roomNightsOccupied;
        private final double occupancyRate;
    }
}
