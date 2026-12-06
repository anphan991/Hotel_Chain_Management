package com.hotel.chain.service;

import com.hotel.chain.dto.response.BranchReportResponseDTO;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Pure JDK OOXML (.xlsx) workbook generator for branch monthly revenue and occupancy reports.
 */
@Component
public class BranchReportExcelExporter {

    public static final String XLSX_MEDIA_TYPE =
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final int STYLE_DEFAULT = 0;
    private static final int STYLE_TITLE = 1;
    private static final int STYLE_SECTION = 2;
    private static final int STYLE_HEADER = 3;
    private static final int STYLE_TEXT = 4;
    private static final int STYLE_INT = 5;
    private static final int STYLE_DECIMAL = 6;
    private static final int STYLE_TOTAL_TEXT = 7;
    private static final int STYLE_TOTAL_INT = 8;
    private static final int STYLE_TOTAL_DECIMAL = 9;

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

        String sheet1Xml = buildOverviewAndRevenueSheet(report, localizedBranch, en);
        String sheet2Xml = buildOccupancySheet(report, localizedBranch, en);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ZipOutputStream zos = new ZipOutputStream(baos, StandardCharsets.UTF_8)) {
            writeZipEntry(zos, "[Content_Types].xml", contentTypesXml());
            writeZipEntry(zos, "_rels/.rels", rootRelsXml());
            writeZipEntry(zos, "xl/workbook.xml", workbookXml(sheet1Name, sheet2Name));
            writeZipEntry(zos, "xl/_rels/workbook.xml.rels", workbookRelsXml());
            writeZipEntry(zos, "xl/styles.xml", stylesXml());
            writeZipEntry(zos, "xl/worksheets/sheet1.xml", sheet1Xml);
            writeZipEntry(zos, "xl/worksheets/sheet2.xml", sheet2Xml);
            zos.finish();
            return baos.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to build Excel report archive", ex);
        }
    }

    private String buildOverviewAndRevenueSheet(
        BranchReportResponseDTO report,
        String localizedBranch,
        boolean en
    ) {
        List<RowData> rows = new ArrayList<>();
        String period = formatPeriod(report.getMonth(), report.getYear());

        rows.add(row(textCell(0, en
            ? "Branch Revenue - Occupancy Monthly Report"
            : "Báo cáo Doanh thu - Công suất Chi nhánh theo Tháng", STYLE_TITLE)));
        rows.add(row(
            textCell(0, en ? "Branch" : "Chi nhánh", STYLE_TOTAL_TEXT),
            textCell(1, localizedBranch, STYLE_TEXT)
        ));
        rows.add(row(
            textCell(0, en ? "Reporting Period" : "Kỳ báo cáo", STYLE_TOTAL_TEXT),
            textCell(1, period, STYLE_TEXT)
        ));
        rows.add(new RowData(List.of()));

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
        rows.add(new RowData(List.of()));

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
        rows.add(new RowData(List.of()));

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

        return renderWorksheetXml(new double[]{34, 24, 24, 24}, rows);
    }

    private String buildOccupancySheet(
        BranchReportResponseDTO report,
        String localizedBranch,
        boolean en
    ) {
        List<RowData> rows = new ArrayList<>();
        String period = formatPeriod(report.getMonth(), report.getYear());

        rows.add(row(textCell(0, en
            ? "Occupancy by Room Type"
            : "Công suất sử dụng theo Hạng phòng", STYLE_TITLE)));
        rows.add(row(
            textCell(0, en ? "Branch" : "Chi nhánh", STYLE_TOTAL_TEXT),
            textCell(1, localizedBranch, STYLE_TEXT)
        ));
        rows.add(row(
            textCell(0, en ? "Reporting Period" : "Kỳ báo cáo", STYLE_TOTAL_TEXT),
            textCell(1, period, STYLE_TEXT)
        ));
        rows.add(new RowData(List.of()));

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

        return renderWorksheetXml(new double[]{16, 36, 16, 20, 18, 18}, rows);
    }

    private String localizeBreakdownLabel(String rawLabel, boolean en) {
        if (!en || !StringUtils.hasText(rawLabel)) {
            return rawLabel;
        }
        String trimmed = rawLabel.trim();
        if ("Doanh thu phòng".equalsIgnoreCase(trimmed)) {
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

    private String renderWorksheetXml(double[] colWidths, List<RowData> rows) {
        StringBuilder sb = new StringBuilder(4096);
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");
        sb.append("<cols>");
        for (int i = 0; i < colWidths.length; i++) {
            int colIdx = i + 1;
            sb.append("<col min=\"").append(colIdx)
                .append("\" max=\"").append(colIdx)
                .append("\" width=\"").append(colWidths[i])
                .append("\" customWidth=\"1\"/>");
        }
        sb.append("</cols>");
        sb.append("<sheetData>");
        for (int r = 0; r < rows.size(); r++) {
            int rowNum = r + 1;
            RowData rowData = rows.get(r);
            sb.append("<row r=\"").append(rowNum).append("\">");
            for (CellData cell : rowData.cells) {
                String ref = columnRef(cell.colIndex) + rowNum;
                if (cell.isNumber) {
                    sb.append("<c r=\"").append(ref)
                        .append("\" s=\"").append(cell.styleIndex)
                        .append("\"><v>").append(cell.value).append("</v></c>");
                } else {
                    sb.append("<c r=\"").append(ref)
                        .append("\" s=\"").append(cell.styleIndex)
                        .append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                        .append(escapeXml(cell.value))
                        .append("</t></is></c>");
                }
            }
            sb.append("</row>");
        }
        sb.append("</sheetData>");
        sb.append("</worksheet>");
        return sb.toString();
    }

    private static String columnRef(int zeroBasedCol) {
        StringBuilder ref = new StringBuilder();
        int col = zeroBasedCol;
        while (col >= 0) {
            ref.insert(0, (char) ('A' + (col % 26)));
            col = (col / 26) - 1;
        }
        return ref.toString();
    }

    private static RowData row(CellData... cells) {
        return new RowData(List.of(cells));
    }

    private static CellData textCell(int colIndex, String value, int styleIndex) {
        return new CellData(colIndex, value != null ? value : "", false, styleIndex);
    }

    private static CellData numberCell(int colIndex, Number value, int styleIndex) {
        String numericText;
        if (value == null) {
            numericText = "0";
        } else if (value instanceof BigDecimal bd) {
            numericText = bd.toPlainString();
        } else if (value instanceof Long || value instanceof Integer) {
            numericText = String.valueOf(value.longValue());
        } else {
            double d = value.doubleValue();
            numericText = Double.isFinite(d) ? BigDecimal.valueOf(d).toPlainString() : "0";
        }
        return new CellData(colIndex, numericText, true, styleIndex);
    }

    private static String escapeXml(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder(input.length() + 16);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c < 0x20 && c != '\t' && c != '\n' && c != '\r') {
                continue;
            }
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append("&quot;");
                case '\'' -> out.append("&apos;");
                default -> out.append(c);
            }
        }
        return out.toString();
    }

    private static void writeZipEntry(ZipOutputStream zos, String path, String xmlContent) throws IOException {
        ZipEntry entry = new ZipEntry(path);
        zos.putNextEntry(entry);
        zos.write(xmlContent.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }

    private static String contentTypesXml() {
        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
              <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
              <Default Extension="xml" ContentType="application/xml"/>
              <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
              <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
              <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
              <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
            </Types>
            """;
    }

    private static String rootRelsXml() {
        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
            </Relationships>
            """;
    }

    private static String workbookXml(String sheet1Name, String sheet2Name) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
            + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
            + "<sheets>"
            + "<sheet name=\"" + escapeXml(sanitizeSheetName(sheet1Name)) + "\" sheetId=\"1\" r:id=\"rId1\"/>"
            + "<sheet name=\"" + escapeXml(sanitizeSheetName(sheet2Name)) + "\" sheetId=\"2\" r:id=\"rId2\"/>"
            + "</sheets>"
            + "</workbook>";
    }

    private static String sanitizeSheetName(String raw) {
        String cleaned = raw.replaceAll("[\\\\/:*?\\[\\]]", " ").trim();
        return cleaned.length() > 31 ? cleaned.substring(0, 31) : cleaned;
    }

    private static String workbookRelsXml() {
        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
              <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
              <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
            </Relationships>
            """;
    }

    private static String stylesXml() {
        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
              <numFmts count="2">
                <numFmt numFmtId="164" formatCode="#,##0"/>
                <numFmt numFmtId="165" formatCode="0.00"/>
              </numFmts>
              <fonts count="4">
                <font><sz val="11"/><name val="Calibri"/></font>
                <font><b/><sz val="14"/><color rgb="FF162B22"/><name val="Calibri"/></font>
                <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
                <font><b/><sz val="11"/><color rgb="FF162B22"/><name val="Calibri"/></font>
              </fonts>
              <fills count="4">
                <fill><patternFill patternType="none"/></fill>
                <fill><patternFill patternType="gray125"/></fill>
                <fill><patternFill patternType="solid"><fgColor rgb="FF1B3B2B"/></patternFill></fill>
                <fill><patternFill patternType="solid"><fgColor rgb="FFF3EFE6"/></patternFill></fill>
              </fills>
              <borders count="2">
                <border><left/><right/><top/><bottom/><diagonal/></border>
                <border>
                  <left style="thin"><color rgb="FFD0D5DD"/></left>
                  <right style="thin"><color rgb="FFD0D5DD"/></right>
                  <top style="thin"><color rgb="FFD0D5DD"/></top>
                  <bottom style="thin"><color rgb="FFD0D5DD"/></bottom>
                  <diagonal/>
                </border>
              </borders>
              <cellStyleXfs count="1">
                <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
              </cellStyleXfs>
              <cellXfs count="10">
                <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
                <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
                <xf numFmtId="0" fontId="3" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
                <xf numFmtId="0" fontId="2" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
                <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"/>
                <xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right"/></xf>
                <xf numFmtId="165" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right"/></xf>
                <xf numFmtId="0" fontId="3" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1"/>
                <xf numFmtId="164" fontId="3" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right"/></xf>
                <xf numFmtId="165" fontId="3" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right"/></xf>
              </cellXfs>
              <cellStyles count="1">
                <cellStyle name="Normal" xfId="0" builtinId="0"/>
              </cellStyles>
            </styleSheet>
            """;
    }

    private record CellData(int colIndex, String value, boolean isNumber, int styleIndex) {
    }

    private record RowData(List<CellData> cells) {
    }
}
