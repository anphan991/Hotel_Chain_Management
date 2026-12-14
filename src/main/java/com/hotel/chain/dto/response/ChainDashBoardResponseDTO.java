package com.hotel.chain.dto.response;

import com.hotel.chain.entity.enums.BookingStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * UC23 / ADM01 - Dữ liệu Executive Dashboard tổng quan toàn chuỗi.
 * Tổng hợp chỉ số vĩ mô, bảng xếp hạng chi nhánh và đơn đặt phòng mới phát sinh.
 */
@Getter
@Builder
public class ChainDashBoardResponseDTO {

    private final int month;
    private final int year;

    private final BigDecimal totalRevenue;
    private final BigDecimal roomRevenue;
    private final BigDecimal serviceRevenue;
    private final long paidInvoiceCount;

    private final long totalBranches;
    private final long activeBranches;
    private final long totalRooms;
    private final long newBookingsThisMonth;
    private final long inHouseBookings;
    private final double averageOccupancyRate;

    private final List<BranchPerformance> branches;
    private final List<RecentBooking> recentBookings;

    @Getter
    @Builder
    public static class BranchPerformance {
        private final Long branchId;
        private final String branchCode;
        private final String branchName;
        private final String city;
        private final Integer starRating;
        private final BigDecimal revenue;
        private final double occupancyRate;
        private final long paidInvoiceCount;
    }

    @Getter
    @Builder
    public static class RecentBooking {
        private final Long bookingId;
        private final String bookingCode;
        private final String branchName;
        private final String customerName;
        private final LocalDate checkInDate;
        private final LocalDate checkOutDate;
        private final BookingStatus status;
        private final String statusLabel;
        private final BigDecimal totalAmount;
        private final LocalDateTime createdAt;
    }
}
