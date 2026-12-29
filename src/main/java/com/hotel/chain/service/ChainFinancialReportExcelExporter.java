package com.hotel.chain.service;

import com.hotel.chain.dto.response.BranchFinancialComparisonRowDTO;
import com.hotel.chain.dto.response.ChainFinancialReportDTO;
import com.hotel.chain.service.OoxmlWorkbookSupport.RowData;
import com.hotel.chain.service.OoxmlWorkbookSupport.SheetSpec;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.hotel.chain.service.OoxmlWorkbookSupport.*;

/**
 * UC29 / ADM05 - Xuất báo cáo tài chính tổng hợp toàn chuỗi (.xlsx) thuần JDK.
 */
@Component
public class ChainFinancialReportExcelExporter {

    public static final String XLSX_MEDIA_TYPE = BranchReportExcelExporter.XLSX_MEDIA_TYPE;

    public byte[] exportChainReport(ChainFinancialReportDTO report, Locale locale) {
        if (report == null) {
            throw new IllegalArgumentException("Dữ liệu báo cáo tài chính toàn chuỗi không được trống.");
        }
        boolean en = locale != null && locale.getLanguage().toLowerCase(Locale.ROOT).startsWith("en");
        String sheetName = en ? "Chain Comparison" : "So sanh toan chuoi";

        return buildWorkbook(List.of(
            new SheetSpec(
                sheetName,
                new double[]{16, 30, 18, 12, 22, 22, 20, 22, 16, 16, 16},
                buildComparisonRows(report, en)
            )
        ));
    }

    private List<RowData> buildComparisonRows(ChainFinancialReportDTO report, boolean en) {
        List<RowData> rows = new ArrayList<>();

        rows.add(row(textCell(0, en
            ? "UTEHotel Collection - Chain Financial Comparison Report"
            : "UTEHotel Collection - Báo cáo tài chính tổng hợp toàn chuỗi", STYLE_TITLE)));
        rows.add(row(
            textCell(0, en ? "Reporting Period" : "Kỳ báo cáo", STYLE_TOTAL_TEXT),
            textCell(1, report.getPeriodLabel(), STYLE_TEXT)
        ));
        rows.add(emptyRow());

        rows.add(row(textCell(0, en ? "1. Chain Summary" : "1. Tổng quan toàn chuỗi", STYLE_SECTION)));
        rows.add(row(
            textCell(0, en ? "Net Revenue (VND)" : "Tổng thực thu (VND)", STYLE_TEXT),
            numberCell(1, report.getTotalNetRevenue(), STYLE_INT)
        ));
        rows.add(row(
            textCell(0, en ? "Room Revenue (VND)" : "Doanh thu tiền phòng (VND)", STYLE_TEXT),
            numberCell(1, report.getTotalRoomRevenue(), STYLE_INT)
        ));
        rows.add(row(
            textCell(0, en ? "Service Revenue (VND)" : "Doanh thu dịch vụ (VND)", STYLE_TEXT),
            numberCell(1, report.getTotalServiceRevenue(), STYLE_INT)
        ));
        rows.add(row(
            textCell(0, en ? "Discounts and Credits (VND)" : "Giảm trừ và ưu đãi (VND)", STYLE_TEXT),
            numberCell(1, report.getTotalDiscount(), STYLE_INT)
        ));
        rows.add(row(
            textCell(0, en ? "Paid Invoices" : "Số hóa đơn hoàn tất", STYLE_TEXT),
            numberCell(1, report.getTotalCompletedBookings(), STYLE_INT)
        ));
        rows.add(row(
            textCell(0, en ? "Average Occupancy (%)" : "Công suất trung bình (%)", STYLE_TEXT),
            numberCell(1, report.getAverageOccupancyRate(), STYLE_DECIMAL)
        ));
        rows.add(emptyRow());

        rows.add(row(textCell(0, en ? "2. Branch Comparison" : "2. Bảng so sánh theo chi nhánh", STYLE_SECTION)));
        rows.add(row(
            textCell(0, en ? "Branch Code" : "Mã chi nhánh", STYLE_HEADER),
            textCell(1, en ? "Branch Name" : "Tên chi nhánh", STYLE_HEADER),
            textCell(2, en ? "City" : "Thành phố", STYLE_HEADER),
            textCell(3, en ? "Rooms" : "Số phòng", STYLE_HEADER),
            textCell(4, en ? "Room Revenue (VND)" : "Tiền phòng (VND)", STYLE_HEADER),
            textCell(5, en ? "Service Revenue (VND)" : "Dịch vụ (VND)", STYLE_HEADER),
            textCell(6, en ? "Discount (VND)" : "Giảm trừ (VND)", STYLE_HEADER),
            textCell(7, en ? "Net Revenue (VND)" : "Thực thu (VND)", STYLE_HEADER),
            textCell(8, en ? "Paid Invoices" : "Số hóa đơn", STYLE_HEADER),
            textCell(9, en ? "Occupancy (%)" : "Công suất (%)", STYLE_HEADER),
            textCell(10, en ? "Share (%)" : "Tỷ trọng (%)", STYLE_HEADER)
        ));

        int totalRooms = 0;
        if (report.getRows() != null && !report.getRows().isEmpty()) {
            for (BranchFinancialComparisonRowDTO item : report.getRows()) {
                totalRooms += item.getRoomCount();
                rows.add(row(
                    textCell(0, item.getBranchCode(), STYLE_TEXT),
                    textCell(1, item.getBranchName(), STYLE_TEXT),
                    textCell(2, item.getCity(), STYLE_TEXT),
                    numberCell(3, item.getRoomCount(), STYLE_INT),
                    numberCell(4, item.getRoomRevenue(), STYLE_INT),
                    numberCell(5, item.getServiceRevenue(), STYLE_INT),
                    numberCell(6, item.getDiscountTotal(), STYLE_INT),
                    numberCell(7, item.getNetRevenue(), STYLE_INT),
                    numberCell(8, item.getCompletedBookings(), STYLE_INT),
                    numberCell(9, item.getOccupancyRate(), STYLE_DECIMAL),
                    numberCell(10, item.getContributionPercent(), STYLE_DECIMAL)
                ));
            }
            rows.add(row(
                textCell(0, "-", STYLE_TOTAL_TEXT),
                textCell(1, en ? "Total Chain" : "Tổng toàn chuỗi", STYLE_TOTAL_TEXT),
                textCell(2, "-", STYLE_TOTAL_TEXT),
                numberCell(3, totalRooms, STYLE_TOTAL_INT),
                numberCell(4, report.getTotalRoomRevenue(), STYLE_TOTAL_INT),
                numberCell(5, report.getTotalServiceRevenue(), STYLE_TOTAL_INT),
                numberCell(6, report.getTotalDiscount(), STYLE_TOTAL_INT),
                numberCell(7, report.getTotalNetRevenue(), STYLE_TOTAL_INT),
                numberCell(8, report.getTotalCompletedBookings(), STYLE_TOTAL_INT),
                numberCell(9, report.getAverageOccupancyRate(), STYLE_TOTAL_DECIMAL),
                numberCell(10, report.getTotalNetRevenue().signum() > 0 ? 100.0 : 0.0, STYLE_TOTAL_DECIMAL)
            ));
        } else {
            rows.add(row(textCell(0, en ? "No branch financial data." : "Chưa có dữ liệu tài chính chi nhánh.", STYLE_TEXT)));
        }

        return rows;
    }
}
