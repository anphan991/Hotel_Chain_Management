package com.hotel.chain.service;

import com.hotel.chain.dto.response.BranchReportResponseDTO;
import com.hotel.chain.service.OoxmlWorkbookSupport.RowData;
import com.hotel.chain.service.OoxmlWorkbookSupport.SheetSpec;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.hotel.chain.service.OoxmlWorkbookSupport.*;

/**
 * Pure JDK OOXML (.xlsx) workbook generator for branch monthly revenue and occupancy reports.
 */
@Component
public class BranchReportExcelExporter {

    public static final String XLSX_MEDIA_TYPE =
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public byte[] exportMonthlyReport(BranchReportResponseDTO report) {
        return exportMonthlyReport(report, LocaleContextHolder.getLocale());
    }

    public byte[] exportMonthlyReport(BranchReportResponseDTO report, Locale locale) {
        if (report == null) {
            throw new IllegalArgumentException("Report data must not be null");
        }
        boolean en = locale != null && locale.getLanguage().toLowerCase(Locale.ROOT).startsWith("en");
        String localizedBranch = I18nTextService.localizeBranchName(
            StringUtils.hasText(report.getBranchName()) ? report.getBranchName() : "-", en);

        String sheet1Name = en ? "Overview - Revenue" : "Tong quan va Doanh thu";
        String sheet2Name = en ? "Room Type Occupancy" : "Cong suat hang phong";

        return buildWorkbook(List.of(
            new SheetSpec(sheet1Name, new double[]{34, 24, 24, 24},
                buildOverviewAndRevenueRows(report, localizedBranch, en)),
            new SheetSpec(sheet2Name, new double[]{16, 36, 16, 20, 18, 18},
                buildOccupancyRows(report, localizedBranch, en))
        ));
    }

    private List<RowData> buildOverviewAndRevenueRows(
        BranchReportResponseDTO report,
        String localizedBranch,
        boolean en
    ) {
        List<RowData> rows = new ArrayList<>();
        String period = formatPeriod(report.getMonth(), report.getYear());

        rows.add(row(textCell(0, en
            ? "Branch Revenue - Occupancy Monthly Report"
            : "Báo cáo doanh thu và công suất chi nhánh theo tháng", STYLE_TITLE)));
        rows.add(row(
            textCell(0, en ? "Branch" : "Chi nhánh", STYLE_TOTAL_TEXT),
            textCell(1, localizedBranch, STYLE_TEXT)
        ));
        rows.add(row(
            textCell(0, en ? "Reporting Period" : "Kỳ báo cáo", STYLE_TOTAL_TEXT),
            textCell(1, period, STYLE_TEXT)
        ));
        rows.add(emptyRow());

        rows.add(row(textCell(0, en ? "1. Key Performance Indicators (KPI)" : "1. Chỉ số tổng quan (KPI)", STYLE_SECTION)));
        rows.add(row(
            textCell(0, en ? "Metric" : "Chỉ tiêu", STYLE_HEADER),
            textCell(1, en ? "Value" : "Giá trị", STYLE_HEADER)
        ));
        rows.add(row(
            textCell(0, en ? "Total Revenue (VND)" : "Tổng doanh thu (VND)", STYLE_TEXT),
            numberCell(1, report.getTotalRevenue(), STYLE_INT)
        ));
        rows.add(row(
            textCell(0, en ? "Room Revenue (VND)" : "Doanh thu phòng (VND)", STYLE_TEXT),
            numberCell(1, report.getTotalRoomRevenue(), STYLE_INT)
        ));
        rows.add(row(
            textCell(0, en ? "Service Revenue (VND)" : "Doanh thu dịch vụ (VND)", STYLE_TEXT),
            numberCell(1, report.getTotalServiceRevenue(), STYLE_INT)
        ));
        rows.add(row(
            textCell(0, en ? "Paid Invoices" : "Số hóa đơn đã thanh toán", STYLE_TEXT),
            numberCell(1, report.getPaidInvoiceCount(), STYLE_INT)
        ));
        rows.add(row(
            textCell(0, en ? "Occupancy Rate (%)" : "Công suất phòng (%)", STYLE_TEXT),
            numberCell(1, report.getOccupancyRate(), STYLE_DECIMAL)
        ));
        rows.add(row(
            textCell(0, en ? "Occupied Room Nights" : "Đêm phòng đã bán", STYLE_TEXT),
            numberCell(1, report.getRoomNightsOccupied(), STYLE_INT)
        ));
        rows.add(row(
            textCell(0, en ? "Available Room Nights" : "Tổng đêm phòng khả dụng", STYLE_TEXT),
            numberCell(1, report.getRoomNightsAvailable(), STYLE_INT)
        ));
        rows.add(emptyRow());

        rows.add(row(textCell(0, en ? "2. Revenue Breakdown" : "2. Cơ cấu nguồn thu", STYLE_SECTION)));
        rows.add(row(
            textCell(0, en ? "Revenue Stream" : "Nguồn doanh thu", STYLE_HEADER),
            textCell(1, en ? "Amount (VND)" : "Số tiền (VND)", STYLE_HEADER),
            textCell(2, en ? "Share (%)" : "Tỷ trọng (%)", STYLE_HEADER)
        ));
        if (report.getRevenueBreakdown() != null && !report.getRevenueBreakdown().isEmpty()) {
            for (var item : report.getRevenueBreakdown()) {
                rows.add(row(
                    textCell(0, localizeBreakdownLabel(item.getLabel(), en), STYLE_TEXT),
                    numberCell(1, item.getAmount(), STYLE_INT),
                    numberCell(2, item.getPercentage(), STYLE_DECIMAL)
                ));
            }
        } else {
            rows.add(row(textCell(0, en ? "No breakdown data available." : "Chưa có dữ liệu cơ cấu doanh thu.", STYLE_TEXT)));
        }
        rows.add(emptyRow());

        rows.add(row(textCell(0, en ? "3. Daily Revenue Detail" : "3. Doanh thu chi tiết theo ngày", STYLE_SECTION)));
        rows.add(row(
            textCell(0, en ? "Date" : "Ngày", STYLE_HEADER),
            textCell(1, en ? "Room Revenue (VND)" : "Doanh thu phòng (VND)", STYLE_HEADER),
            textCell(2, en ? "Service Revenue (VND)" : "Doanh thu dịch vụ (VND)", STYLE_HEADER),
            textCell(3, en ? "Total Revenue (VND)" : "Tổng doanh thu (VND)", STYLE_HEADER)
        ));

        BigDecimal sumRoom = BigDecimal.ZERO;
        BigDecimal sumService = BigDecimal.ZERO;
        BigDecimal sumTotal = BigDecimal.ZERO;

        if (report.getDailyRevenue() != null && !report.getDailyRevenue().isEmpty()) {
            for (var day : report.getDailyRevenue()) {
                BigDecimal roomRev = toBigDecimal(day.getRoomRevenue());
                BigDecimal serviceRev = toBigDecimal(day.getServiceRevenue());
                BigDecimal dayTotal = toBigDecimal(day.getTotalRevenue());
                sumRoom = sumRoom.add(roomRev);
                sumService = sumService.add(serviceRev);
                sumTotal = sumTotal.add(dayTotal);
                rows.add(row(
                    textCell(0, formatDate(day.getDate()), STYLE_TEXT),
                    numberCell(1, roomRev, STYLE_INT),
                    numberCell(2, serviceRev, STYLE_INT),
                    numberCell(3, dayTotal, STYLE_INT)
                ));
            }
            rows.add(row(
                textCell(0, en ? "Total" : "Tổng cộng", STYLE_TOTAL_TEXT),
                numberCell(1, sumRoom, STYLE_TOTAL_INT),
                numberCell(2, sumService, STYLE_TOTAL_INT),
                numberCell(3, sumTotal, STYLE_TOTAL_INT)
            ));
        } else {
            rows.add(row(textCell(0, en ? "No daily revenue records." : "Chưa có dữ liệu doanh thu theo ngày.", STYLE_TEXT)));
        }

        return rows;
    }

    private List<RowData> buildOccupancyRows(
        BranchReportResponseDTO report,
        String localizedBranch,
        boolean en
    ) {
        List<RowData> rows = new ArrayList<>();
        String period = formatPeriod(report.getMonth(), report.getYear());

        rows.add(row(textCell(0, en
            ? "Occupancy by Room Type"
            : "Công suất sử dụng theo hạng phòng", STYLE_TITLE)));
        rows.add(row(
            textCell(0, en ? "Branch" : "Chi nhánh", STYLE_TOTAL_TEXT),
            textCell(1, localizedBranch, STYLE_TEXT)
        ));
        rows.add(row(
            textCell(0, en ? "Reporting Period" : "Kỳ báo cáo", STYLE_TOTAL_TEXT),
            textCell(1, period, STYLE_TEXT)
        ));
        rows.add(emptyRow());

        rows.add(row(
            textCell(0, en ? "Room Type ID" : "Mã hạng phòng", STYLE_HEADER),
            textCell(1, en ? "Room Type Name" : "Tên hạng phòng", STYLE_HEADER),
            textCell(2, en ? "Total Rooms" : "Tổng số phòng", STYLE_HEADER),
            textCell(3, en ? "Available Nights" : "Đêm khả dụng", STYLE_HEADER),
            textCell(4, en ? "Occupied Nights" : "Đêm đã bán", STYLE_HEADER),
            textCell(5, en ? "Occupancy (%)" : "Công suất (%)", STYLE_HEADER)
        ));

        long totalRooms = 0L;
        long totalAvailable = 0L;
        long totalOccupied = 0L;

        if (report.getOccupancyByRoomType() != null && !report.getOccupancyByRoomType().isEmpty()) {
            for (var item : report.getOccupancyByRoomType()) {
                long rooms = toLong(item.getTotalRooms());
                long avail = toLong(item.getRoomNightsAvailable());
                long occ = toLong(item.getRoomNightsOccupied());
                totalRooms += rooms;
                totalAvailable += avail;
                totalOccupied += occ;
                String roomTypeName = I18nTextService.localizeRoomName(item.getRoomTypeName(), en);
                rows.add(row(
                    numberCell(0, item.getRoomTypeId(), STYLE_INT),
                    textCell(1, roomTypeName, STYLE_TEXT),
                    numberCell(2, rooms, STYLE_INT),
                    numberCell(3, avail, STYLE_INT),
                    numberCell(4, occ, STYLE_INT),
                    numberCell(5, item.getOccupancyRate(), STYLE_DECIMAL)
                ));
            }
            double overallRate = totalAvailable > 0
                ? (totalOccupied * 100.0d) / totalAvailable
                : 0.0d;
            rows.add(row(
                textCell(0, "-", STYLE_TOTAL_TEXT),
                textCell(1, en ? "Total" : "Tổng cộng", STYLE_TOTAL_TEXT),
                numberCell(2, totalRooms, STYLE_TOTAL_INT),
                numberCell(3, totalAvailable, STYLE_TOTAL_INT),
                numberCell(4, totalOccupied, STYLE_TOTAL_INT),
                numberCell(5, overallRate, STYLE_TOTAL_DECIMAL)
            ));
        } else {
            rows.add(row(textCell(0, en ? "No room type occupancy records." : "Chưa có dữ liệu công suất theo hạng phòng.", STYLE_TEXT)));
        }

        return rows;
    }

    private String localizeBreakdownLabel(String rawLabel, boolean en) {
        if (!en || !StringUtils.hasText(rawLabel)) {
            return rawLabel;
        }
        String trimmed = rawLabel.trim();
        if ("Doanh thu phòng".equalsIgnoreCase(trimmed) || "Doanh thu tiền phòng".equalsIgnoreCase(trimmed)) {
            return "Room Revenue";
        }
        if ("Doanh thu dịch vụ".equalsIgnoreCase(trimmed)) {
            return "Service Revenue";
        }
        return rawLabel;
    }

    private String formatPeriod(Integer month, Integer year) {
        int m = month != null ? month : 0;
        int y = year != null ? year : 0;
        return String.format("%02d/%04d", m, y);
    }

    private String formatDate(Object rawDate) {
        if (rawDate == null) {
            return "-";
        }
        if (rawDate instanceof TemporalAccessor temporal) {
            return DATE_FORMAT.format(temporal);
        }
        return String.valueOf(rawDate);
    }

    private BigDecimal toBigDecimal(Number number) {
        if (number == null) {
            return BigDecimal.ZERO;
        }
        if (number instanceof BigDecimal bd) {
            return bd;
        }
        return BigDecimal.valueOf(number.doubleValue());
    }

    private long toLong(Number number) {
        return number != null ? number.longValue() : 0L;
    }
}
