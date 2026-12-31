package com.hotel.chain.mapper;

import com.hotel.chain.dto.response.BranchFinancialComparisonRowDTO;
import com.hotel.chain.dto.response.ChainFinancialReportDTO;
import com.hotel.chain.entity.HotelBranch;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * Manual mapper chuyển đổi số liệu tổng hợp sang DTO báo cáo tài chính toàn chuỗi (UC29).
 * Không phụ thuộc Repository.
 */
@Component
public class ChainFinancialReportMapper {

    public BranchFinancialComparisonRowDTO toComparisonRow(
        HotelBranch branch,
        String localizedBranchName,
        String localizedCity,
        int roomCount,
        BigDecimal roomRevenue,
        BigDecimal serviceRevenue,
        BigDecimal discountTotal,
        BigDecimal netRevenue,
        long completedBookings,
        double occupancyRate,
        BigDecimal chainNetRevenue
    ) {
        BigDecimal safeNet = amount(netRevenue);
        return BranchFinancialComparisonRowDTO.builder()
            .branchId(branch.getId())
            .branchCode(branch.getBranchCode())
            .branchName(localizedBranchName)
            .city(localizedCity)
            .starRating(branch.getStarRating())
            .roomCount(roomCount)
            .roomRevenue(amount(roomRevenue))
            .serviceRevenue(amount(serviceRevenue))
            .discountTotal(amount(discountTotal))
            .netRevenue(safeNet)
            .completedBookings(completedBookings)
            .occupancyRate(roundOneDecimal(occupancyRate))
            .contributionPercent(percentage(safeNet, chainNetRevenue))
            .build();
    }

    public ChainFinancialReportDTO toReportDto(
        String periodType,
        String periodLabel,
        LocalDate fromDate,
        LocalDate toDate,
        Integer month,
        Integer year,
        Integer quarter,
        List<BranchFinancialComparisonRowDTO> rows,
        double averageOccupancyRate
    ) {
        List<BranchFinancialComparisonRowDTO> safeRows = rows != null ? rows : List.of();
        BigDecimal totalRoom = BigDecimal.ZERO;
        BigDecimal totalService = BigDecimal.ZERO;
        BigDecimal totalDiscount = BigDecimal.ZERO;
        BigDecimal totalNet = BigDecimal.ZERO;
        long totalInvoices = 0L;

        for (BranchFinancialComparisonRowDTO row : safeRows) {
            totalRoom = totalRoom.add(amount(row.getRoomRevenue()));
            totalService = totalService.add(amount(row.getServiceRevenue()));
            totalDiscount = totalDiscount.add(amount(row.getDiscountTotal()));
            totalNet = totalNet.add(amount(row.getNetRevenue()));
            totalInvoices += row.getCompletedBookings();
        }

        return ChainFinancialReportDTO.builder()
            .periodType(periodType)
            .periodLabel(periodLabel)
            .fromDate(fromDate)
            .toDate(toDate)
            .month(month)
            .year(year)
            .quarter(quarter)
            .totalRoomRevenue(totalRoom)
            .totalServiceRevenue(totalService)
            .totalDiscount(totalDiscount)
            .totalNetRevenue(totalNet)
            .totalCompletedBookings(totalInvoices)
            .averageOccupancyRate(roundOneDecimal(averageOccupancyRate))
            .rows(safeRows)
            .build();
    }

    private static double percentage(BigDecimal part, BigDecimal total) {
        if (total == null || total.signum() <= 0 || part == null || part.signum() <= 0) {
            return 0.0;
        }
        return roundOneDecimal(part.doubleValue() * 100.0 / total.doubleValue());
    }

    private static double roundOneDecimal(double value) {
        if (!Double.isFinite(value)) {
            return 0.0;
        }
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private static BigDecimal amount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
