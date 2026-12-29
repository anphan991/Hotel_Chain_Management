package com.hotel.chain.service.impl;

import com.hotel.chain.dto.response.BranchFinancialComparisonRowDTO;
import com.hotel.chain.dto.response.ChainFinancialReportDTO;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.mapper.ChainFinancialReportMapper;
import com.hotel.chain.repository.BookingDetailRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.repository.RoomRepository;
import com.hotel.chain.repository.projection.BookingStayProjection;
import com.hotel.chain.repository.projection.InvoiceComparisonProjection;
import com.hotel.chain.service.ChainFinancialReportExcelExporter;
import com.hotel.chain.service.ChainFinancialReportService;
import com.hotel.chain.service.I18nTextService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChainFinancialReportServiceImpl implements ChainFinancialReportService {

    private static final EnumSet<BookingStatus> OCCUPANCY_STATUSES = EnumSet.of(
        BookingStatus.CONFIRMED,
        BookingStatus.CHECKED_IN,
        BookingStatus.CHECKED_OUT
    );
    private static final DateTimeFormatter LABEL_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final HotelBranchRepository branchRepository;
    private final InvoiceRepository invoiceRepository;
    private final BookingDetailRepository bookingDetailRepository;
    private final RoomRepository roomRepository;
    private final ChainFinancialReportMapper reportMapper;
    private final ChainFinancialReportExcelExporter excelExporter;
    private final I18nTextService i18nTextService;

    @Override
    public ChainFinancialReportDTO generateComparisonReport(
        String periodType,
        Integer month,
        Integer quarter,
        Integer year,
        LocalDate fromDate,
        LocalDate toDate
    ) {
        ResolvedPeriod period = resolvePeriod(periodType, month, quarter, year, fromDate, toDate);
        LocalDateTime fromTime = period.from().atStartOfDay();
        LocalDateTime toExclusiveTime = period.toInclusive().plusDays(1).atStartOfDay();
        LocalDate toExclusiveDate = period.toInclusive().plusDays(1);
        long daysInPeriod = Math.max(1L, ChronoUnit.DAYS.between(period.from(), toExclusiveDate));

        List<HotelBranch> branches = branchRepository.findAll().stream()
            .sorted(Comparator.comparing(
                HotelBranch::getIsActive,
                Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(HotelBranch::getId))
            .toList();

        List<BranchAggregate> aggregates = new ArrayList<>(branches.size());
        BigDecimal chainNetTotal = BigDecimal.ZERO;
        long totalOccupiedNights = 0L;
        long totalAvailableNights = 0L;

        for (HotelBranch branch : branches) {
            List<InvoiceComparisonProjection> invoices = invoiceRepository
                .findPaidComparisonByBranchAndPeriod(branch.getId(), fromTime, toExclusiveTime);

            BigDecimal roomRevenue = BigDecimal.ZERO;
            BigDecimal serviceRevenue = BigDecimal.ZERO;
            BigDecimal discountTotal = BigDecimal.ZERO;
            BigDecimal netRevenue = BigDecimal.ZERO;
            long completedBookings = invoices.size();

            for (InvoiceComparisonProjection row : invoices) {
                BigDecimal room = safe(row.getRoomCharge());
                BigDecimal service = safe(row.getServiceCharge());
                BigDecimal discount = safe(row.getDiscountAmount()).add(safe(row.getServiceCreditApplied()));
                BigDecimal net = row.getTotalAmount() != null
                    ? row.getTotalAmount()
                    : room.add(service).subtract(discount).max(BigDecimal.ZERO);

                roomRevenue = roomRevenue.add(room);
                serviceRevenue = serviceRevenue.add(service);
                discountTotal = discountTotal.add(discount);
                netRevenue = netRevenue.add(net);
            }

            List<Room> branchRooms = roomRepository.findByBranchIdWithRoomType(branch.getId());
            int roomCount = branchRooms.size();
            long availableNights = (long) roomCount * daysInPeriod;

            List<BookingStayProjection> stays = bookingDetailRepository.findStaysOverlappingPeriod(
                branch.getId(), period.from(), toExclusiveDate, OCCUPANCY_STATUSES
            );
            long occupiedNights = 0L;
            for (BookingStayProjection stay : stays) {
                occupiedNights += overlapNights(stay, period.from(), toExclusiveDate);
            }

            double occupancyRate = percentage(occupiedNights, availableNights);
            chainNetTotal = chainNetTotal.add(netRevenue);
            totalOccupiedNights += occupiedNights;
            totalAvailableNights += availableNights;

            aggregates.add(new BranchAggregate(
                branch, roomCount, roomRevenue, serviceRevenue, discountTotal,
                netRevenue, completedBookings, occupancyRate
            ));
        }

        final BigDecimal finalChainNet = chainNetTotal;
        List<BranchFinancialComparisonRowDTO> rows = aggregates.stream()
            .map(agg -> reportMapper.toComparisonRow(
                agg.branch(),
                i18nTextService.branchName(agg.branch().getBranchName()),
                i18nTextService.city(agg.branch().getCity()),
                agg.roomCount(),
                agg.roomRevenue(),
                agg.serviceRevenue(),
                agg.discountTotal(),
                agg.netRevenue(),
                agg.completedBookings(),
                agg.occupancyRate(),
                finalChainNet
            ))
            .sorted(Comparator.comparing(
                BranchFinancialComparisonRowDTO::getNetRevenue,
                Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();

        double averageOccupancy = percentage(totalOccupiedNights, totalAvailableNights);
        return reportMapper.toReportDto(
            period.periodType(),
            period.label(),
            period.from(),
            period.toInclusive(),
            period.month(),
            period.year(),
            period.quarter(),
            rows,
            averageOccupancy
        );
    }

    @Override
    public byte[] exportComparisonExcel(
        String periodType,
        Integer month,
        Integer quarter,
        Integer year,
        LocalDate fromDate,
        LocalDate toDate
    ) {
        ChainFinancialReportDTO report = generateComparisonReport(
            periodType, month, quarter, year, fromDate, toDate
        );
        return excelExporter.exportChainReport(report, LocaleContextHolder.getLocale());
    }

    private ResolvedPeriod resolvePeriod(
        String rawType,
        Integer month,
        Integer quarter,
        Integer year,
        LocalDate fromDate,
        LocalDate toDate
    ) {
        LocalDate today = LocalDate.now();
        int safeYear = (year != null && year >= 2000 && year <= 2100) ? year : today.getYear();
        int safeMonth = (month != null && month >= 1 && month <= 12) ? month : today.getMonthValue();
        int defaultQuarter = ((today.getMonthValue() - 1) / 3) + 1;
        int safeQuarter = (quarter != null && quarter >= 1 && quarter <= 4) ? quarter : defaultQuarter;

        String type = StringUtils.hasText(rawType)
            ? rawType.trim().toUpperCase(Locale.ROOT)
            : "MONTH";

        return switch (type) {
            case "QUARTER" -> {
                int startMonth = (safeQuarter - 1) * 3 + 1;
                LocalDate start = LocalDate.of(safeYear, startMonth, 1);
                LocalDate end = start.plusMonths(3).minusDays(1);
                yield new ResolvedPeriod(
                    "QUARTER",
                    "Quý " + safeQuarter + "/" + safeYear,
                    start,
                    end,
                    safeMonth,
                    safeYear,
                    safeQuarter
                );
            }
            case "YEAR" -> {
                LocalDate start = LocalDate.of(safeYear, 1, 1);
                LocalDate end = LocalDate.of(safeYear, 12, 31);
                yield new ResolvedPeriod(
                    "YEAR",
                    "Năm " + safeYear,
                    start,
                    end,
                    safeMonth,
                    safeYear,
                    safeQuarter
                );
            }
            case "CUSTOM" -> {
                LocalDate start = fromDate != null ? fromDate : today.withDayOfMonth(1);
                LocalDate end = toDate != null ? toDate : today;
                if (end.isBefore(start)) {
                    throw new IllegalArgumentException("Ngày kết thúc không được nhỏ hơn ngày bắt đầu.");
                }
                yield new ResolvedPeriod(
                    "CUSTOM",
                    "Từ " + LABEL_DATE_FMT.format(start) + " đến " + LABEL_DATE_FMT.format(end),
                    start,
                    end,
                    safeMonth,
                    safeYear,
                    safeQuarter
                );
            }
            default -> {
                YearMonth ym = YearMonth.of(safeYear, safeMonth);
                yield new ResolvedPeriod(
                    "MONTH",
                    String.format("Tháng %02d/%04d", safeMonth, safeYear),
                    ym.atDay(1),
                    ym.atEndOfMonth(),
                    safeMonth,
                    safeYear,
                    safeQuarter
                );
            }
        };
    }

    private static long overlapNights(BookingStayProjection stay, LocalDate from, LocalDate toExclusive) {
        LocalDate start = stay.getCheckInDate().isBefore(from) ? from : stay.getCheckInDate();
        LocalDate end = stay.getCheckOutDate().isAfter(toExclusive) ? toExclusive : stay.getCheckOutDate();
        return Math.max(0L, ChronoUnit.DAYS.between(start, end));
    }

    private static double percentage(long value, long total) {
        if (total <= 0) {
            return 0.0;
        }
        return BigDecimal.valueOf((double) value * 100.0 / total)
            .setScale(1, RoundingMode.HALF_UP)
            .doubleValue();
    }

    private static BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private record BranchAggregate(
        HotelBranch branch,
        int roomCount,
        BigDecimal roomRevenue,
        BigDecimal serviceRevenue,
        BigDecimal discountTotal,
        BigDecimal netRevenue,
        long completedBookings,
        double occupancyRate
    ) {
    }

    private record ResolvedPeriod(
        String periodType,
        String label,
        LocalDate from,
        LocalDate toInclusive,
        int month,
        int year,
        int quarter
    ) {
    }
}
