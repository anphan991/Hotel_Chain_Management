package com.hotel.chain.mapper;

import com.hotel.chain.dto.response.BranchReportResponseDTO;
import com.hotel.chain.dto.response.ChainDashBoardResponseDTO;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.service.I18nTextService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * UC23 / ADM01 - Mapper chuyển dữ liệu tổng hợp chuỗi thành {@link ChainDashBoardResponseDTO}.
 * Không phụ thuộc repository; service tự tổng hợp số liệu rồi truyền vào.
 */
@Component
@RequiredArgsConstructor
public class ChainDashboardMapper {

    private final I18nTextService i18nTextService;

    public ChainDashBoardResponseDTO.BranchPerformance toBranchPerformance(
        HotelBranch branch,
        BranchReportResponseDTO report
    ) {
        return ChainDashBoardResponseDTO.BranchPerformance.builder()
            .branchId(branch.getId())
            .branchCode(branch.getBranchCode())
            .branchName(i18nTextService.branchName(branch.getBranchName()))
            .city(i18nTextService.city(branch.getCity()))
            .starRating(branch.getStarRating())
            .revenue(amount(report.getTotalRevenue()))
            .occupancyRate(report.getOccupancyRate())
            .paidInvoiceCount(report.getPaidInvoiceCount())
            .build();
    }

    public ChainDashBoardResponseDTO.RecentBooking toRecentBooking(Booking booking) {
        String customerName = booking.getCustomer() != null
            ? booking.getCustomer().getFullName()
            : null;
        return ChainDashBoardResponseDTO.RecentBooking.builder()
            .bookingId(booking.getId())
            .bookingCode(booking.getBookingCode())
            .branchName(booking.getBranch() != null
                ? i18nTextService.branchName(booking.getBranch().getBranchName())
                : null)
            .customerName(customerName)
            .checkInDate(booking.getCheckInDate())
            .checkOutDate(booking.getCheckOutDate())
            .status(booking.getStatus())
            .statusLabel(i18nTextService.bookingStatus(booking.getStatus(), null))
            .totalAmount(amount(booking.getTotalAmount()))
            .createdAt(booking.getCreatedAt())
            .build();
    }

    private static BigDecimal amount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
