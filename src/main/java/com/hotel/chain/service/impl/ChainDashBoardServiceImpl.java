package com.hotel.chain.service.impl;

import com.hotel.chain.dto.response.BranchReportResponseDTO;
import com.hotel.chain.dto.response.ChainDashBoardResponseDTO;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.service.I18nTextService;
import com.hotel.chain.repository.BookingRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.RoomRepository;
import com.hotel.chain.service.BranchReportService;
import com.hotel.chain.service.ChainDashBoardService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChainDashBoardServiceImpl implements ChainDashBoardService {

    private static final int RECENT_BOOKING_LIMIT = 10;

    private final HotelBranchRepository branchRepository;
    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final BranchReportService branchReportService;
    private final I18nTextService i18nTextService;

    @Override
    public ChainDashBoardResponseDTO getChainOverview(int month, int year) {
        if (month < 1 || month > 12) {
            throw new IllegalArgumentException("Tháng phải nằm trong khoảng 1 - 12.");
        }
        if (year < 2000 || year > 2100) {
            throw new IllegalArgumentException("Năm báo cáo không hợp lệ.");
        }

        YearMonth period = YearMonth.of(year, month);
        LocalDateTime fromTime = period.atDay(1).atStartOfDay();
        LocalDateTime toTime = period.plusMonths(1).atDay(1).atStartOfDay();

        List<HotelBranch> allBranches = branchRepository.findAll();
        List<HotelBranch> activeBranches =
            branchRepository.findByIsActiveTrueOrderByStarRatingDescIdAsc();

        BigDecimal totalRevenue = BigDecimal.ZERO;
        BigDecimal roomRevenue = BigDecimal.ZERO;
        BigDecimal serviceRevenue = BigDecimal.ZERO;
        long paidInvoiceCount = 0L;
        long weightedOccupiedNights = 0L;
        long totalAvailableNights = 0L;

        List<ChainDashBoardResponseDTO.BranchPerformance> branches = new ArrayList<>();
        for (HotelBranch branch : activeBranches) {
            BranchReportResponseDTO report = branchReportService.generateBranchReport(
                branch.getId(), month, year);

            BigDecimal branchRevenue = amount(report.getTotalRevenue());
            totalRevenue = totalRevenue.add(branchRevenue);
            roomRevenue = roomRevenue.add(amount(report.getTotalRoomRevenue()));
            serviceRevenue = serviceRevenue.add(amount(report.getTotalServiceRevenue()));
            paidInvoiceCount += report.getPaidInvoiceCount();
            weightedOccupiedNights += report.getRoomNightsOccupied();
            totalAvailableNights += report.getRoomNightsAvailable();

            branches.add(toBranchPerformance(branch, report));
        }
        branches.sort(Comparator.comparing(
            ChainDashBoardResponseDTO.BranchPerformance::getRevenue,
            Comparator.nullsLast(Comparator.reverseOrder())));

        List<ChainDashBoardResponseDTO.RecentBooking> recentBookings = bookingRepository
            .findRecentChainBookings(PageRequest.of(0, RECENT_BOOKING_LIMIT)).stream()
            .map(this::toRecentBooking)
            .toList();

        return ChainDashBoardResponseDTO.builder()
            .month(month)
            .year(year)
            .totalRevenue(totalRevenue)
            .roomRevenue(roomRevenue)
            .serviceRevenue(serviceRevenue)
            .paidInvoiceCount(paidInvoiceCount)
            .totalBranches(allBranches.size())
            .activeBranches(activeBranches.size())
            .totalRooms(roomRepository.count())
            .newBookingsThisMonth(bookingRepository.countByCreatedAtBetween(fromTime, toTime))
            .inHouseBookings(bookingRepository.countByStatus(BookingStatus.CHECKED_IN))
            .averageOccupancyRate(percentage(weightedOccupiedNights, totalAvailableNights))
            .branches(branches)
            .recentBookings(recentBookings)
            .build();
    }

    private ChainDashBoardResponseDTO.BranchPerformance toBranchPerformance(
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

    private ChainDashBoardResponseDTO.RecentBooking toRecentBooking(Booking booking) {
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

    private static double percentage(long value, long total) {
        if (total <= 0) {
            return 0.0;
        }
        return BigDecimal.valueOf((double) value * 100.0 / total)
            .setScale(1, RoundingMode.HALF_UP)
            .doubleValue();
    }

    private static BigDecimal amount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
