package com.hotel.chain.service.impl;

import com.hotel.chain.dto.response.BranchReportResponseDTO;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.exception.ResourceNotFoundException;
import com.hotel.chain.repository.BookingDetailRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.repository.RoomRepository;
import com.hotel.chain.repository.projection.BookingStayProjection;
import com.hotel.chain.repository.projection.InvoiceRevenueProjection;
import com.hotel.chain.service.BranchReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BranchReportServiceImpl implements BranchReportService {

    /**
     * Chỉ các đơn đã xác nhận / đang lưu trú / đã trả phòng mới được tính vào công suất.
     * PENDING (chưa cọc) và CANCELLED không chiếm phòng thực tế.
     */
    private static final EnumSet<BookingStatus> OCCUPANCY_STATUSES = EnumSet.of(
        BookingStatus.CONFIRMED,
        BookingStatus.CHECKED_IN,
        BookingStatus.CHECKED_OUT
    );

    private final InvoiceRepository invoiceRepository;
    private final BookingDetailRepository bookingDetailRepository;
    private final RoomRepository roomRepository;
    private final HotelBranchRepository branchRepository;

    @Override
    public BranchReportResponseDTO generateBranchReport(Long branchId, int month, int year) {
        if (month < 1 || month > 12) {
            throw new IllegalArgumentException("Tháng phải nằm trong khoảng 1 - 12.");
        }
        if (year < 2000 || year > 2100) {
            throw new IllegalArgumentException("Năm báo cáo không hợp lệ.");
        }

        HotelBranch branch = branchRepository.findById(branchId)
            .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chi nhánh ID: " + branchId));

        YearMonth period = YearMonth.of(year, month);
        LocalDate fromDate = period.atDay(1);
        LocalDate toDate = period.plusMonths(1).atDay(1);

        RevenueSummary revenue = summarizeRevenue(branchId, fromDate, toDate, period);
        OccupancySummary occupancy = summarizeOccupancy(branchId, fromDate, toDate, period);

        return BranchReportResponseDTO.builder()
            .branchId(branch.getId())
            .branchName(branch.getBranchName())
            .month(month)
            .year(year)
            .totalRoomRevenue(revenue.totalRoom())
            .totalServiceRevenue(revenue.totalService())
            .totalRevenue(revenue.total())
            .paidInvoiceCount(revenue.paidInvoiceCount())
            .occupancyRate(occupancy.occupancyRate())
            .roomNightsAvailable(occupancy.roomNightsAvailable())
            .roomNightsOccupied(occupancy.roomNightsOccupied())
            .dailyRevenue(revenue.dailyRevenue())
            .revenueBreakdown(revenue.breakdown())
            .occupancyByRoomType(occupancy.byRoomType())
            .build();
    }

    private RevenueSummary summarizeRevenue(Long branchId, LocalDate fromDate, LocalDate toDate, YearMonth period) {
        LocalDateTime fromTime = fromDate.atStartOfDay();
        LocalDateTime toTime = toDate.atStartOfDay();

        // Doanh thu chỉ ghi nhận trên hóa đơn đã tất toán (PAID), tại thời điểm check-out.
        // Tiền cọc của hóa đơn PARTIALLY_PAID là khoản phải trả, chưa phải doanh thu.
        List<InvoiceRevenueProjection> invoiceRows =
            invoiceRepository.findPaidRevenueByBranchAndPeriod(branchId, fromTime, toTime);

        Map<LocalDate, BigDecimal[]> revenueByDay = new TreeMap<>();
        for (int day = 1; day <= period.lengthOfMonth(); day++) {
            revenueByDay.put(fromDate.withDayOfMonth(day),
                new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }

        BigDecimal totalRoom = BigDecimal.ZERO;
        BigDecimal totalService = BigDecimal.ZERO;
        long paidInvoiceCount = 0;
        for (InvoiceRevenueProjection row : invoiceRows) {
            if (row.getRecognizedAt() == null) {
                continue;
            }
            paidInvoiceCount++;
            BigDecimal room = amount(row.getRoomCharge());
            BigDecimal service = amount(row.getServiceCharge());
            BigDecimal[] bucket = revenueByDay.computeIfAbsent(row.getRecognizedAt().toLocalDate(),
                key -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            bucket[0] = bucket[0].add(room);
            bucket[1] = bucket[1].add(service);
            totalRoom = totalRoom.add(room);
            totalService = totalService.add(service);
        }

        BigDecimal totalRevenue = totalRoom.add(totalService);

        List<BranchReportResponseDTO.DailyRevenuePoint> dailyRevenue = revenueByDay.entrySet().stream()
            .map(entry -> BranchReportResponseDTO.DailyRevenuePoint.builder()
                .date(entry.getKey())
                .roomRevenue(entry.getValue()[0])
                .serviceRevenue(entry.getValue()[1])
                .totalRevenue(entry.getValue()[0].add(entry.getValue()[1]))
                .build())
            .toList();

        List<BranchReportResponseDTO.RevenueShare> breakdown = List.of(
            BranchReportResponseDTO.RevenueShare.builder()
                .label("Doanh thu tiền phòng")
                .amount(totalRoom)
                .percentage(percentage(totalRoom, totalRevenue))
                .build(),
            BranchReportResponseDTO.RevenueShare.builder()
                .label("Doanh thu dịch vụ")
                .amount(totalService)
                .percentage(percentage(totalService, totalRevenue))
                .build()
        );

        return new RevenueSummary(totalRoom, totalService, totalRevenue,
            paidInvoiceCount, dailyRevenue, breakdown);
    }

    private OccupancySummary summarizeOccupancy(Long branchId, LocalDate fromDate, LocalDate toDate, YearMonth period) {
        List<Room> rooms = roomRepository.findByBranchIdWithRoomType(branchId);
        Map<Long, Long> roomsByType = new LinkedHashMap<>();
        Map<Long, String> roomTypeNames = new LinkedHashMap<>();
        for (Room room : rooms) {
            Long typeId = room.getRoomType().getId();
            roomsByType.merge(typeId, 1L, Long::sum);
            roomTypeNames.putIfAbsent(typeId, room.getRoomType().getTypeName());
        }

        List<BookingStayProjection> stays = bookingDetailRepository
            .findStaysOverlappingPeriod(branchId, fromDate, toDate, OCCUPANCY_STATUSES);

        Map<Long, Long> occupiedNightsByType = new LinkedHashMap<>();
        long occupiedNights = 0;
        for (BookingStayProjection stay : stays) {
            long nights = overlapNights(stay, fromDate, toDate);
            if (nights <= 0) {
                continue;
            }
            occupiedNights += nights;
            occupiedNightsByType.merge(stay.getRoomTypeId(), nights, Long::sum);
        }

        long daysInMonth = period.lengthOfMonth();
        long roomNightsAvailable = (long) rooms.size() * daysInMonth;

        List<BranchReportResponseDTO.RoomTypeOccupancy> byRoomType = new ArrayList<>();
        for (Map.Entry<Long, Long> entry : roomsByType.entrySet()) {
            Long typeId = entry.getKey();
            long typeRooms = entry.getValue();
            long typeAvailable = typeRooms * daysInMonth;
            long typeOccupied = occupiedNightsByType.getOrDefault(typeId, 0L);
            byRoomType.add(BranchReportResponseDTO.RoomTypeOccupancy.builder()
                .roomTypeId(typeId)
                .roomTypeName(roomTypeNames.getOrDefault(typeId, "Hạng phòng #" + typeId))
                .totalRooms(typeRooms)
                .roomNightsAvailable(typeAvailable)
                .roomNightsOccupied(typeOccupied)
                .occupancyRate(percentage(typeOccupied, typeAvailable))
                .build());
        }
        byRoomType.sort(Comparator.comparing(BranchReportResponseDTO.RoomTypeOccupancy::getRoomTypeName));

        return new OccupancySummary(occupiedNights, roomNightsAvailable,
            percentage(occupiedNights, roomNightsAvailable), byRoomType);
    }

    private static long overlapNights(BookingStayProjection stay, LocalDate from, LocalDate to) {
        LocalDate start = stay.getCheckInDate().isBefore(from) ? from : stay.getCheckInDate();
        LocalDate end = stay.getCheckOutDate().isAfter(to) ? to : stay.getCheckOutDate();
        return Math.max(0L, ChronoUnit.DAYS.between(start, end));
    }

    private static double percentage(long value, long total) {
        if (total <= 0) {
            return 0.0;
        }
        return round((double) value * 100.0 / total);
    }

    private static double percentage(BigDecimal value, BigDecimal total) {
        if (total == null || total.signum() <= 0) {
            return 0.0;
        }
        return round(value.doubleValue() * 100.0 / total.doubleValue());
    }

    private static double round(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private static BigDecimal amount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private record RevenueSummary(
        BigDecimal totalRoom,
        BigDecimal totalService,
        BigDecimal total,
        long paidInvoiceCount,
        List<BranchReportResponseDTO.DailyRevenuePoint> dailyRevenue,
        List<BranchReportResponseDTO.RevenueShare> breakdown
    ) {
    }

    private record OccupancySummary(
        long roomNightsOccupied,
        long roomNightsAvailable,
        double occupancyRate,
        List<BranchReportResponseDTO.RoomTypeOccupancy> byRoomType
    ) {
    }
}
