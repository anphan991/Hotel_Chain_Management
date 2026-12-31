package com.hotel.chain.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Tiện ích dùng chung để kết xuất tệp Excel (.xlsx) thuần JDK OOXML ZIP.
 */
final class OoxmlWorkbookSupport {

    static final int STYLE_DEFAULT = 0;
    static final int STYLE_TITLE = 1;
    static final int STYLE_SECTION = 2;
    static final int STYLE_HEADER = 3;
    static final int STYLE_TEXT = 4;
    static final int STYLE_INT = 5;
    static final int STYLE_DECIMAL = 6;
    static final int STYLE_TOTAL_TEXT = 7;
    static final int STYLE_TOTAL_INT = 8;
    static final int STYLE_TOTAL_DECIMAL = 9;

    private OoxmlWorkbookSupport() {
    }

    static byte[] buildWorkbook(List<SheetSpec> sheets) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ZipOutputStream zos = new ZipOutputStream(baos, StandardCharsets.UTF_8)) {
            writeZipEntry(zos, "[Content_Types].xml", contentTypesXml(sheets.size()));
            writeZipEntry(zos, "_rels/.rels", rootRelsXml());
            writeZipEntry(zos, "xl/workbook.xml", workbookXml(sheets));
            writeZipEntry(zos, "xl/_rels/workbook.xml.rels", workbookRelsXml(sheets.size()));
            writeZipEntry(zos, "xl/styles.xml", stylesXml());
            for (int i = 0; i < sheets.size(); i++) {
                SheetSpec sheet = sheets.get(i);
                writeZipEntry(
                    zos,
                    "xl/worksheets/sheet" + (i + 1) + ".xml",
                    renderWorksheetXml(sheet.colWidths(), sheet.rows())
                );
            }
            zos.finish();
            return baos.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("Không thể tạo tệp Excel báo cáo", ex);
        }
    }

    static RowData row(CellData... cells) {
        return new RowData(List.of(cells));
    }

    static RowData emptyRow() {
        return new RowData(List.of());
    }

    static CellData textCell(int colIndex, String value, int styleIndex) {
        return new CellData(colIndex, value != null ? value : "", false, styleIndex);
    }

    static CellData numberCell(int colIndex, Number value, int styleIndex) {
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

    private static String renderWorksheetXml(double[] colWidths, List<RowData> rows) {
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
            for (CellData cell : rowData.cells()) {
                String ref = columnRef(cell.colIndex()) + rowNum;
                if (cell.isNumber()) {
                    sb.append("<c r=\"").append(ref)
                        .append("\" s=\"").append(cell.styleIndex())
                        .append("\"><v>").append(cell.value()).append("</v></c>");
                } else {
                    sb.append("<c r=\"").append(ref)
                        .append("\" s=\"").append(cell.styleIndex())
                        .append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                        .append(escapeXml(cell.value()))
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

    private static String contentTypesXml(int sheetCount) {
        StringBuilder sb = new StringBuilder(512);
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            .append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">")
            .append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>")
            .append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>")
            .append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>");
        for (int i = 1; i <= sheetCount; i++) {
            sb.append("<Override PartName=\"/xl/worksheets/sheet").append(i)
                .append(".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
        }
        sb.append("<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>")
            .append("</Types>");
        return sb.toString();
    }

    private static String rootRelsXml() {
        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
            </Relationships>
            """;
    }

    private static String workbookXml(List<SheetSpec> sheets) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            .append("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
            .append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">")
            .append("<sheets>");
        for (int i = 0; i < sheets.size(); i++) {
            int id = i + 1;
            sb.append("<sheet name=\"").append(escapeXml(sanitizeSheetName(sheets.get(i).name())))
                .append("\" sheetId=\"").append(id)
                .append("\" r:id=\"rId").append(id).append("\"/>");
        }
        sb.append("</sheets></workbook>");
        return sb.toString();
    }

    private static String sanitizeSheetName(String raw) {
        String cleaned = (raw != null ? raw : "Sheet").replaceAll("[\\\\/:*?\\[\\]]", " ").trim();
        return cleaned.length() > 31 ? cleaned.substring(0, 31) : cleaned;
    }

    private static String workbookRelsXml(int sheetCount) {
        StringBuilder sb = new StringBuilder(512);
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
            .append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
        for (int i = 1; i <= sheetCount; i++) {
            sb.append("<Relationship Id=\"rId").append(i)
                .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet")
                .append(i).append(".xml\"/>");
        }
        sb.append("<Relationship Id=\"rId").append(sheetCount + 1)
            .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>")
            .append("</Relationships>");
        return sb.toString();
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

    record SheetSpec(String name, double[] colWidths, List<RowData> rows) {
    }

    record CellData(int colIndex, String value, boolean isNumber, int styleIndex) {
    }

    record RowData(List<CellData> cells) {
    }
}
