package com.hotel.chain.service.impl;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.hotel.chain.dto.response.BookedRoomItemDTO;
import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.Payment;
import com.hotel.chain.entity.enums.InvoiceStatus;
import com.hotel.chain.entity.enums.PaymentMethod;
import com.hotel.chain.entity.enums.PaymentStatus;
import com.hotel.chain.entity.enums.TransactionType;
import com.hotel.chain.service.QrInvoiceService;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class QrInvoiceServiceImpl implements QrInvoiceService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private static final Color FOREST = new Color(36, 56, 44);
    private static final Color BRONZE = new Color(156, 126, 84);
    private static final Color GOLD_LIGHT = new Color(212, 184, 134);
    private static final Color IVORY = new Color(250, 248, 244);
    private static final Color IVORY_ALT = new Color(253, 251, 248);
    private static final Color BORDER = new Color(229, 221, 208);
    private static final Color TEXT_DARK = new Color(25, 24, 22);
    private static final Color TEXT_MUTED = new Color(93, 88, 80);

    private static final List<String> REGULAR_FONT_CANDIDATES = List.of(
        "C:/Windows/Fonts/arial.ttf",
        "C:/Windows/Fonts/tahoma.ttf",
        "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf"
    );

    private static final List<String> BOLD_FONT_CANDIDATES = List.of(
        "C:/Windows/Fonts/arialbd.ttf",
        "C:/Windows/Fonts/tahomabd.ttf",
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"
    );

    @Value("${app.base-url:http://localhost:8889}")
    private String configuredBaseUrl;

    @Override
    public String buildLookupUrl(String baseUrl, String bookingCode, String phone) {
        String root = StringUtils.hasText(baseUrl) ? baseUrl.trim() : configuredBaseUrl;
        if (!StringUtils.hasText(root)) {
            root = "http://localhost:8889";
        }
        while (root.endsWith("/")) {
            root = root.substring(0, root.length() - 1);
        }
        StringBuilder sb = new StringBuilder(root).append("/lookup");
        if (StringUtils.hasText(bookingCode)) {
            sb.append("?bookingCode=").append(URLEncoder.encode(bookingCode.trim(), StandardCharsets.UTF_8));
            if (StringUtils.hasText(phone)) {
                sb.append("&phone=").append(URLEncoder.encode(phone.trim(), StandardCharsets.UTF_8));
            }
        }
        return sb.toString();
    }

    @Override
    public String buildDefaultLookupUrl(String bookingCode, String phone) {
        return buildLookupUrl(configuredBaseUrl, bookingCode, phone);
    }

    @Override
    public byte[] generateQrPng(String content, int size) {
        if (!StringUtils.hasText(content)) {
            throw new IllegalArgumentException("Nội dung tạo mã QR không được để trống.");
        }
        int safeSize = Math.max(120, Math.min(size, 640));
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 1);

            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(content.trim(), BarcodeFormat.QR_CODE, safeSize, safeSize, hints);
            try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                MatrixToImageWriter.writeToStream(matrix, "PNG", out);
                return out.toByteArray();
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Không thể khởi tạo hình ảnh mã QR tra cứu.", ex);
        }
    }

    @Override
    public byte[] generateBookingInvoicePdf(
        OnlineBookingResponseDTO booking,
        Invoice invoice,
        List<Payment> payments,
        String baseUrl
    ) {
        if (booking == null) {
            throw new IllegalArgumentException("Thiếu thông tin đơn đặt phòng để tạo hóa đơn PDF.");
        }
        PdfFontBundle fonts = loadPdfFonts();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 34, 34, 32, 32);
            PdfWriter.getInstance(document, out);
            document.open();

            addHeaderBanner(document, booking, invoice, fonts);
            addInfoSummary(document, booking, invoice, fonts);
            addRoomsTable(document, booking, fonts);
            addFinancialSummary(document, booking, invoice, fonts);
            addPaymentsHistory(document, payments, fonts);
            addQrVerificationFooter(document, booking, baseUrl, fonts);

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Không thể xuất tệp hóa đơn PDF lúc này.", ex);
        }
    }

    private void addHeaderBanner(
        Document document,
        OnlineBookingResponseDTO booking,
        Invoice invoice,
        PdfFontBundle fonts
    ) throws DocumentException {
        PdfPTable banner = new PdfPTable(new float[]{54f, 46f});
        banner.setWidthPercentage(100);
        banner.setSpacingAfter(0f);

        PdfPCell left = new PdfPCell();
        left.setBackgroundColor(FOREST);
        left.setBorder(Rectangle.NO_BORDER);
        left.setPaddingTop(16f);
        left.setPaddingBottom(16f);
        left.setPaddingLeft(16f);
        left.setPaddingRight(8f);
        left.setVerticalAlignment(Element.ALIGN_MIDDLE);

        PdfPTable brandLockup = new PdfPTable(new float[]{12f, 88f});
        brandLockup.setWidthPercentage(100);

        PdfPCell emblemCell = new PdfPCell(new Phrase(fonts.txt("UH"), fonts.emblemText));
        emblemCell.setBackgroundColor(FOREST);
        emblemCell.setBorderColor(BRONZE);
        emblemCell.setBorderWidth(1.1f);
        emblemCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        emblemCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        emblemCell.setPaddingTop(6f);
        emblemCell.setPaddingBottom(6f);
        brandLockup.addCell(emblemCell);

        PdfPCell brandTextCell = new PdfPCell();
        brandTextCell.setBackgroundColor(FOREST);
        brandTextCell.setBorder(Rectangle.NO_BORDER);
        brandTextCell.setPaddingLeft(10f);
        brandTextCell.setPaddingTop(1f);
        brandTextCell.setPaddingBottom(1f);
        brandTextCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        Paragraph brandMain = new Paragraph(fonts.txt("UTEHOTEL COLLECTION"), fonts.bannerTitle);
        brandMain.setLeading(16f);
        brandTextCell.addElement(brandMain);
        Paragraph sub = new Paragraph(fonts.txt("RESORTS - HERITAGE VIETNAM"), fonts.bannerSub);
        sub.setLeading(10f);
        sub.setSpacingBefore(3f);
        brandTextCell.addElement(sub);
        brandLockup.addCell(brandTextCell);

        left.addElement(brandLockup);
        banner.addCell(left);

        PdfPCell right = new PdfPCell();
        right.setBackgroundColor(FOREST);
        right.setBorder(Rectangle.NO_BORDER);
        right.setPaddingTop(16f);
        right.setPaddingBottom(16f);
        right.setPaddingLeft(8f);
        right.setPaddingRight(16f);
        right.setHorizontalAlignment(Element.ALIGN_RIGHT);
        right.setVerticalAlignment(Element.ALIGN_MIDDLE);

        Paragraph rightKicker = new Paragraph(fonts.txt("CHỨNG TỪ LƯU TRÚ TRỰC TUYẾN"), fonts.bannerSub);
        rightKicker.setAlignment(Element.ALIGN_RIGHT);
        rightKicker.setLeading(10f);
        right.addElement(rightKicker);

        Paragraph docTitle = new Paragraph(fonts.txt("HÓA ĐƠN ĐIỆN TỬ"), fonts.bannerTitleRight);
        docTitle.setAlignment(Element.ALIGN_RIGHT);
        docTitle.setLeading(17f);
        docTitle.setSpacingBefore(3f);
        right.addElement(docTitle);

        String docCode = invoice != null && StringUtils.hasText(invoice.getInvoiceNumber())
            ? invoice.getInvoiceNumber()
            : "BK-" + booking.getBookingCode();
        Paragraph docNumber = new Paragraph(
            fonts.txt("Số hóa đơn: " + docCode + "  |  " + DATE_TIME_FMT.format(LocalDateTime.now())),
            fonts.bannerMeta
        );
        docNumber.setAlignment(Element.ALIGN_RIGHT);
        docNumber.setLeading(11f);
        docNumber.setSpacingBefore(4f);
        right.addElement(docNumber);

        banner.addCell(right);
        document.add(banner);

        PdfPTable goldRule = new PdfPTable(1);
        goldRule.setWidthPercentage(100);
        goldRule.setSpacingAfter(14f);
        PdfPCell ruleCell = new PdfPCell(new Phrase(""));
        ruleCell.setFixedHeight(2.5f);
        ruleCell.setBackgroundColor(BRONZE);
        ruleCell.setBorder(Rectangle.NO_BORDER);
        goldRule.addCell(ruleCell);
        document.add(goldRule);
    }

    private void addInfoSummary(
        Document document,
        OnlineBookingResponseDTO booking,
        Invoice invoice,
        PdfFontBundle fonts
    ) throws DocumentException {
        PdfPTable grid = new PdfPTable(new float[]{49f, 2f, 49f});
        grid.setWidthPercentage(100);
        grid.setSpacingAfter(13f);

        PdfPCell customerCell = borderedCardCell(IVORY);
        customerCell.addElement(cardHeader("THÔNG TIN KHÁCH HÀNG", fonts));
        PdfPTable custKv = createKeyValueTable();
        addKeyValueRow(custKv, "Mã đặt phòng", booking.getBookingCode(), fonts);
        addKeyValueRow(custKv, "Trạng thái đơn", safeStr(booking.getStatusLabel()), fonts);
        addKeyValueRow(custKv, "Khách lưu trú", safeStr(booking.getCustomerName()), fonts);
        addKeyValueRow(custKv, "Số điện thoại", safeStr(booking.getCustomerPhone()), fonts);
        addKeyValueRow(custKv, "Email", safeStr(booking.getCustomerEmail()), fonts);
        if (invoice != null) {
            addKeyValueRow(custKv, "Hóa đơn", resolveInvoiceStatusLabel(invoice.getStatus()), fonts);
        }
        customerCell.addElement(custKv);
        grid.addCell(customerCell);

        PdfPCell spacerCell = new PdfPCell();
        spacerCell.setBorder(Rectangle.NO_BORDER);
        spacerCell.setBackgroundColor(Color.WHITE);
        grid.addCell(spacerCell);

        PdfPCell stayCell = borderedCardCell(IVORY);
        stayCell.addElement(cardHeader("CHI NHÁNH VÀ LỊCH TRÌNH", fonts));
        PdfPTable stayKv = createKeyValueTable();
        addKeyValueRow(stayKv, "Chi nhánh", safeStr(booking.getBranchName()), fonts);
        addKeyValueRow(stayKv, "Địa chỉ", safeStr(booking.getBranchAddress()), fonts);
        addKeyValueRow(stayKv, "Hotline", safeStr(booking.getBranchPhone()), fonts);
        String checkInStr = booking.getCheckInDate() != null ? DATE_FMT.format(booking.getCheckInDate()) + " (từ 14:00)" : "-";
        String checkOutStr = booking.getCheckOutDate() != null ? DATE_FMT.format(booking.getCheckOutDate()) + " (trước 12:00)" : "-";
        addKeyValueRow(stayKv, "Nhận phòng", checkInStr, fonts);
        addKeyValueRow(stayKv, "Trả phòng", checkOutStr, fonts);
        addKeyValueRow(stayKv, "Thời gian lưu trú", Math.max(1L, booking.getTotalNights()) + " đêm", fonts);
        stayCell.addElement(stayKv);
        grid.addCell(stayCell);

        document.add(grid);
    }

    private void addRoomsTable(Document document, OnlineBookingResponseDTO booking, PdfFontBundle fonts) throws DocumentException {
        document.add(sectionHeading("CHI TIẾT PHÒNG LƯU TRÚ", fonts));

        PdfPTable table = new PdfPTable(new float[]{14f, 34f, 26f, 8f, 18f});
        table.setWidthPercentage(100);
        table.setSpacingAfter(12f);

        addHeaderCell(table, fonts.txt("Phòng"), Element.ALIGN_LEFT, fonts);
        addHeaderCell(table, fonts.txt("Hạng phòng"), Element.ALIGN_LEFT, fonts);
        addHeaderCell(table, fonts.txt("Lưu trú"), Element.ALIGN_LEFT, fonts);
        addHeaderCell(table, fonts.txt("Đêm"), Element.ALIGN_CENTER, fonts);
        addHeaderCell(table, fonts.txt("Thành tiền"), Element.ALIGN_RIGHT, fonts);

        List<BookedRoomItemDTO> items = booking.getBookedItems();
        if (items != null && !items.isEmpty()) {
            int rowIdx = 0;
            for (BookedRoomItemDTO item : items) {
                Color rowBg = (rowIdx++ % 2 == 1) ? IVORY_ALT : Color.WHITE;
                addBodyCell(table, fonts.txt("Phòng " + safeStr(item.getRoomNumber())), Element.ALIGN_LEFT, fonts.bodyBold, rowBg);
                addBodyCell(table, fonts.txt(safeStr(item.getRoomTypeName())), Element.ALIGN_LEFT, fonts.body, rowBg);
                String stayRange = (item.getCheckInDate() != null ? DATE_FMT.format(item.getCheckInDate()) : "")
                    + " đến "
                    + (item.getCheckOutDate() != null ? DATE_FMT.format(item.getCheckOutDate()) : "");
                addBodyCell(table, fonts.txt(stayRange), Element.ALIGN_LEFT, fonts.bodySmall, rowBg);
                addBodyCell(table, fonts.txt(String.valueOf(Math.max(1L, item.getTotalNights()))), Element.ALIGN_CENTER, fonts.body, rowBg);
                addBodyCell(table, fonts.txt(formatVnd(item.getLineTotal())), Element.ALIGN_RIGHT, fonts.bodyBold, rowBg);
            }
        } else {
            addBodyCell(table, fonts.txt("-"), Element.ALIGN_LEFT, fonts.body, Color.WHITE);
            addBodyCell(table, fonts.txt(safeStr(booking.getRoomTypeName())), Element.ALIGN_LEFT, fonts.body, Color.WHITE);
            String stayRange = (booking.getCheckInDate() != null ? DATE_FMT.format(booking.getCheckInDate()) : "")
                + " đến "
                + (booking.getCheckOutDate() != null ? DATE_FMT.format(booking.getCheckOutDate()) : "");
            addBodyCell(table, fonts.txt(stayRange), Element.ALIGN_LEFT, fonts.bodySmall, Color.WHITE);
            addBodyCell(table, fonts.txt(String.valueOf(Math.max(1L, booking.getTotalNights()))), Element.ALIGN_CENTER, fonts.body, Color.WHITE);
            addBodyCell(table, fonts.txt(formatVnd(booking.getTotalAmount())), Element.ALIGN_RIGHT, fonts.bodyBold, Color.WHITE);
        }

        document.add(table);
    }

    private void addFinancialSummary(
        Document document,
        OnlineBookingResponseDTO booking,
        Invoice invoice,
        PdfFontBundle fonts
    ) throws DocumentException {
        document.add(sectionHeading("TỔNG KẾT THANH TOÁN VÀ HÓA ĐƠN", fonts));

        PdfPTable table = new PdfPTable(new float[]{70f, 30f});
        table.setWidthPercentage(100);
        table.setSpacingAfter(12f);

        if (invoice != null) {
            addSummaryRow(table, "Tiền phòng theo đơn giá", formatVnd(invoice.getRoomCharge()), false, fonts);
            if (isPositive(invoice.getServiceCharge())) {
                addSummaryRow(table, "Phí dịch vụ phát sinh tại chi nhánh", formatVnd(invoice.getServiceCharge()), false, fonts);
            }
            if (isPositive(invoice.getDiscountAmount())) {
                addSummaryRow(table, "Ưu đãi hạng thành viên và điểm thưởng", "-" + formatVnd(invoice.getDiscountAmount()), false, fonts);
            }
            if (isPositive(invoice.getServiceCreditApplied())) {
                addSummaryRow(table, "Credit dịch vụ đã khấu trừ", "-" + formatVnd(invoice.getServiceCreditApplied()), false, fonts);
            }
            addSummaryRow(table, "Tổng giá trị sau ưu đãi", formatVnd(invoice.getTotalAmount()), false, fonts);
            addSummaryRow(table, "Khoản đã thanh toán trước", formatVnd(invoice.getDepositDeducted()), false, fonts);
            addSummaryRow(table, "Số tiền còn lại cần thanh toán", formatVnd(invoice.getRemainingAmount()), true, fonts);
        } else {
            BigDecimal total = safeAmount(booking.getTotalAmount());
            BigDecimal paid = safeAmount(booking.getDepositAmount());
            BigDecimal remaining = total.subtract(paid).max(BigDecimal.ZERO);
            addSummaryRow(table, "Tổng giá trị đơn đặt phòng", formatVnd(total), false, fonts);
            String paidLabel = booking.getStatus() != null && "PENDING".equals(booking.getStatus().name())
                ? "Khoản thanh toán trước (chờ hoàn tất)"
                : "Khoản đã thanh toán trước";
            addSummaryRow(table, paidLabel, formatVnd(paid), false, fonts);
            addSummaryRow(table, "Còn lại dự kiến khi trả phòng", formatVnd(remaining), true, fonts);
        }

        document.add(table);
    }

    private void addPaymentsHistory(Document document, List<Payment> payments, PdfFontBundle fonts) throws DocumentException {
        if (payments == null || payments.isEmpty()) {
            return;
        }
        document.add(sectionHeading("LỊCH SỬ GIAO DỊCH", fonts));

        PdfPTable table = new PdfPTable(new float[]{19f, 18f, 13f, 22f, 13f, 15f});
        table.setWidthPercentage(100);
        table.setSpacingAfter(12f);

        addHeaderCell(table, fonts.txt("Thời gian"), Element.ALIGN_LEFT, fonts);
        addHeaderCell(table, fonts.txt("Loại giao dịch"), Element.ALIGN_LEFT, fonts);
        addHeaderCell(table, fonts.txt("Phương thức"), Element.ALIGN_LEFT, fonts);
        addHeaderCell(table, fonts.txt("Mã giao dịch"), Element.ALIGN_LEFT, fonts);
        addHeaderCell(table, fonts.txt("Trạng thái"), Element.ALIGN_CENTER, fonts);
        addHeaderCell(table, fonts.txt("Số tiền"), Element.ALIGN_RIGHT, fonts);

        int rowIdx = 0;
        for (Payment p : payments) {
            Color rowBg = (rowIdx++ % 2 == 1) ? IVORY_ALT : Color.WHITE;
            String timeStr = p.getPaymentTime() != null ? DATE_TIME_FMT.format(p.getPaymentTime()) : "-";
            addBodyCell(table, fonts.txt(timeStr), Element.ALIGN_LEFT, fonts.bodySmall, rowBg);
            addBodyCell(table, fonts.txt(resolveTransactionTypeLabel(p.getTransactionType())), Element.ALIGN_LEFT, fonts.bodySmall, rowBg);
            addBodyCell(table, fonts.txt(resolvePaymentMethodLabel(p.getPaymentMethod())), Element.ALIGN_LEFT, fonts.bodySmall, rowBg);
            addBodyCell(table, fonts.txt(formatDisplayTxCode(p.getTransactionCode())), Element.ALIGN_LEFT, fonts.bodySmall, rowBg);
            addBodyCell(table, fonts.txt(resolvePaymentStatusLabel(p.getPaymentStatus())), Element.ALIGN_CENTER, fonts.bodySmall, rowBg);
            addBodyCell(table, fonts.txt(formatVnd(p.getAmount())), Element.ALIGN_RIGHT, fonts.bodyBold, rowBg);
        }

        document.add(table);
    }

    private void addQrVerificationFooter(
        Document document,
        OnlineBookingResponseDTO booking,
        String baseUrl,
        PdfFontBundle fonts
    ) throws DocumentException, IOException {
        String lookupUrl = buildLookupUrl(baseUrl, booking.getBookingCode(), booking.getCustomerPhone());
        byte[] qrPng = generateQrPng(lookupUrl, 160);
        Image qrImage = Image.getInstance(qrPng);
        qrImage.scaleAbsolute(82f, 82f);

        PdfPTable footer = new PdfPTable(new float[]{74f, 2f, 24f});
        footer.setWidthPercentage(100);
        footer.setSpacingBefore(4f);

        PdfPCell noteCell = borderedCardCell(IVORY);
        noteCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        noteCell.addElement(cardHeader("TRA CỨU HÓA ĐƠN TRỰC TUYẾN", fonts));
        Paragraph p1 = new Paragraph(
            fonts.txt("Quý khách có thể quét mã QR bên cạnh để mở nhanh trang tra cứu hóa đơn cho đơn "
                + booking.getBookingCode() + ", kiểm tra trạng thái lưu trú và tải lại bản PDF bất cứ lúc nào."),
            fonts.bodySmall
        );
        p1.setLeading(12.5f);
        p1.setSpacingBefore(4f);
        noteCell.addElement(p1);

        Paragraph p2 = new Paragraph(
            fonts.txt("Chính sách lưu trú: Nhận phòng từ 14:00, trả phòng trước 12:00. Hỗ trợ hủy miễn phí và hoàn khoản trả trước 48 giờ trước giờ nhận phòng 14:00."),
            fonts.mutedSmall
        );
        p2.setLeading(12f);
        p2.setSpacingBefore(6f);
        noteCell.addElement(p2);
        footer.addCell(noteCell);

        PdfPCell gapCell = new PdfPCell();
        gapCell.setBorder(Rectangle.NO_BORDER);
        gapCell.setBackgroundColor(Color.WHITE);
        footer.addCell(gapCell);

        PdfPCell qrCell = borderedCardCell(Color.WHITE);
        qrCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        qrCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        qrCell.setPadding(8f);
        qrImage.setAlignment(Element.ALIGN_CENTER);
        qrCell.addElement(qrImage);
        Paragraph qrCaption = new Paragraph(fonts.txt("Quét để tra cứu hóa đơn"), fonts.mutedTiny);
        qrCaption.setAlignment(Element.ALIGN_CENTER);
        qrCaption.setLeading(9.5f);
        qrCaption.setSpacingBefore(4f);
        qrCell.addElement(qrCaption);
        footer.addCell(qrCell);

        document.add(footer);
    }

    private Paragraph sectionHeading(String titleText, PdfFontBundle fonts) {
        Paragraph title = new Paragraph(fonts.txt(titleText), fonts.sectionTitle);
        title.setSpacingAfter(6f);
        return title;
    }

    private Paragraph cardHeader(String headerText, PdfFontBundle fonts) {
        Paragraph p = new Paragraph(fonts.txt(headerText), fonts.sectionKicker);
        p.setLeading(11f);
        p.setSpacingAfter(6f);
        return p;
    }

    private PdfPTable createKeyValueTable() {
        PdfPTable kv = new PdfPTable(new float[]{42f, 58f});
        kv.setWidthPercentage(100);
        return kv;
    }

    private void addKeyValueRow(PdfPTable kv, String label, String value, PdfFontBundle fonts) {
        PdfPCell labelCell = new PdfPCell(new Phrase(fonts.txt(label), fonts.mutedSmall));
        labelCell.setBorder(Rectangle.NO_BORDER);
        labelCell.setBackgroundColor(IVORY);
        labelCell.setPaddingTop(2.2f);
        labelCell.setPaddingBottom(2.2f);
        labelCell.setPaddingLeft(0f);
        labelCell.setPaddingRight(4f);
        kv.addCell(labelCell);

        PdfPCell valCell = new PdfPCell(new Phrase(fonts.txt(StringUtils.hasText(value) ? value : "-"), fonts.bodySmallBold));
        valCell.setBorder(Rectangle.NO_BORDER);
        valCell.setBackgroundColor(IVORY);
        valCell.setPaddingTop(2.2f);
        valCell.setPaddingBottom(2.2f);
        valCell.setPaddingLeft(0f);
        valCell.setPaddingRight(0f);
        kv.addCell(valCell);
    }

    private PdfPCell borderedCardCell(Color bgColor) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(bgColor);
        cell.setBorderColor(BORDER);
        cell.setBorderWidth(0.75f);
        cell.setPadding(11f);
        return cell;
    }

    private void addHeaderCell(PdfPTable table, String text, int alignment, PdfFontBundle fonts) {
        PdfPCell cell = new PdfPCell(new Phrase(text, fonts.tableHeader));
        cell.setBackgroundColor(FOREST);
        cell.setBorderColor(FOREST);
        cell.setPaddingTop(7.5f);
        cell.setPaddingBottom(7.5f);
        cell.setPaddingLeft(8f);
        cell.setPaddingRight(8f);
        cell.setHorizontalAlignment(alignment);
        table.addCell(cell);
    }

    private void addBodyCell(PdfPTable table, String text, int alignment, Font font, Color bgColor) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bgColor);
        cell.setBorderColor(BORDER);
        cell.setPaddingTop(7f);
        cell.setPaddingBottom(7f);
        cell.setPaddingLeft(8f);
        cell.setPaddingRight(8f);
        cell.setHorizontalAlignment(alignment);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        table.addCell(cell);
    }

    private void addSummaryRow(
        PdfPTable table,
        String label,
        String amountText,
        boolean highlight,
        PdfFontBundle fonts
    ) {
        PdfPCell labelCell = new PdfPCell(new Phrase(fonts.txt(label), highlight ? fonts.bodyBold : fonts.body));
        labelCell.setBackgroundColor(highlight ? IVORY : Color.WHITE);
        labelCell.setBorderColor(highlight ? BRONZE : BORDER);
        labelCell.setPaddingTop(highlight ? 8.5f : 7f);
        labelCell.setPaddingBottom(highlight ? 8.5f : 7f);
        labelCell.setPaddingLeft(9f);
        labelCell.setPaddingRight(9f);
        table.addCell(labelCell);

        PdfPCell valCell = new PdfPCell(new Phrase(fonts.txt(amountText), highlight ? fonts.highlightAmount : fonts.bodyBold));
        valCell.setBackgroundColor(highlight ? IVORY : Color.WHITE);
        valCell.setBorderColor(highlight ? BRONZE : BORDER);
        valCell.setPaddingTop(highlight ? 8.5f : 7f);
        valCell.setPaddingBottom(highlight ? 8.5f : 7f);
        valCell.setPaddingLeft(9f);
        valCell.setPaddingRight(9f);
        valCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        valCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        table.addCell(valCell);
    }

    private String formatVnd(BigDecimal amount) {
        BigDecimal safe = safeAmount(amount);
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMaximumFractionDigits(0);
        return nf.format(safe) + " đ";
    }

    private BigDecimal safeAmount(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private boolean isPositive(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) > 0;
    }

    private String safeStr(String s) {
        return StringUtils.hasText(s) ? s.trim() : "-";
    }

    private String resolveInvoiceStatusLabel(InvoiceStatus status) {
        if (status == null) {
            return "Chưa phát hành";
        }
        return switch (status) {
            case UNPAID -> "Chưa thanh toán";
            case PARTIALLY_PAID -> "Đã thanh toán một phần";
            case PAID -> "Đã thanh toán đầy đủ";
            case CANCELLED -> "Đã hủy";
        };
    }

    private String resolveTransactionTypeLabel(TransactionType type) {
        if (type == null) {
            return "-";
        }
        return switch (type) {
            case DEPOSIT -> "Thanh toán trước";
            case FINAL_PAYMENT -> "Quyết toán trả phòng";
            case REFUND -> "Hoàn khoản";
        };
    }

    private String formatDisplayTxCode(String rawCode) {
        if (!StringUtils.hasText(rawCode)) {
            return "-";
        }
        String trimmed = rawCode.trim();
        if (trimmed.startsWith("PAYOS-")) {
            return "VQR-" + trimmed.substring(6);
        }
        return trimmed;
    }

    private String resolvePaymentMethodLabel(PaymentMethod method) {
        if (method == null) {
            return "-";
        }
        return switch (method) {
            case CASH -> "Tiền mặt";
            case BANK_TRANSFER -> "Chuyển khoản";
            case CREDIT_CARD -> "Thẻ tín dụng";
            case PAYOS -> "VietQR";
        };
    }

    private String resolvePaymentStatusLabel(PaymentStatus status) {
        if (status == null) {
            return "-";
        }
        return switch (status) {
            case SUCCESS -> "Thành công";
            case FAILED -> "Thất bại";
            case PENDING -> "Đang xử lý";
        };
    }

    private PdfFontBundle loadPdfFonts() {
        try {
            String regularPath = findFirstExistingFont(REGULAR_FONT_CANDIDATES);
            if (regularPath != null) {
                BaseFont regularBase = BaseFont.createFont(regularPath, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
                String boldPath = findFirstExistingFont(BOLD_FONT_CANDIDATES);
                BaseFont boldBase = boldPath != null
                    ? BaseFont.createFont(boldPath, BaseFont.IDENTITY_H, BaseFont.EMBEDDED)
                    : regularBase;
                return new PdfFontBundle(regularBase, boldBase, true);
            }
        } catch (Exception ignored) {
            // Fall through to built-in Helvetica + ASCII normalization when system TTF fonts are unavailable.
        }
        try {
            BaseFont regularBase = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            BaseFont boldBase = BaseFont.createFont(BaseFont.HELVETICA_BOLD, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            return new PdfFontBundle(regularBase, boldBase, false);
        } catch (Exception ex) {
            throw new IllegalStateException("Không thể khởi tạo phông chữ PDF.", ex);
        }
    }

    private String findFirstExistingFont(List<String> candidates) {
        for (String path : candidates) {
            try {
                Path p = Path.of(path);
                if (Files.isRegularFile(p) && Files.isReadable(p)) {
                    return p.toAbsolutePath().toString();
                }
            } catch (Exception ignored) {
                // Continue trying next font candidate.
            }
        }
        return null;
    }

    private static final class PdfFontBundle {
        private final boolean unicodeSupported;
        private final Font emblemText;
        private final Font bannerTitle;
        private final Font bannerSub;
        private final Font bannerTitleRight;
        private final Font bannerMeta;
        private final Font sectionKicker;
        private final Font sectionTitle;
        private final Font tableHeader;
        private final Font body;
        private final Font bodyBold;
        private final Font bodySmall;
        private final Font bodySmallBold;
        private final Font mutedSmall;
        private final Font mutedTiny;
        private final Font highlightAmount;

        private PdfFontBundle(BaseFont regular, BaseFont bold, boolean unicodeSupported) {
            this.unicodeSupported = unicodeSupported;
            this.emblemText = new Font(bold, 11f, Font.NORMAL, Color.WHITE);
            this.bannerTitle = new Font(bold, 14.5f, Font.NORMAL, Color.WHITE);
            this.bannerSub = new Font(bold, 7.5f, Font.NORMAL, GOLD_LIGHT);
            this.bannerTitleRight = new Font(bold, 13.5f, Font.NORMAL, Color.WHITE);
            this.bannerMeta = new Font(regular, 8f, Font.NORMAL, new Color(229, 221, 208));
            this.sectionKicker = new Font(bold, 8f, Font.NORMAL, BRONZE);
            this.sectionTitle = new Font(bold, 9.8f, Font.NORMAL, FOREST);
            this.tableHeader = new Font(bold, 8.5f, Font.NORMAL, Color.WHITE);
            this.body = new Font(regular, 9f, Font.NORMAL, TEXT_DARK);
            this.bodyBold = new Font(bold, 9f, Font.NORMAL, TEXT_DARK);
            this.bodySmall = new Font(regular, 8.2f, Font.NORMAL, TEXT_DARK);
            this.bodySmallBold = new Font(bold, 8.2f, Font.NORMAL, TEXT_DARK);
            this.mutedSmall = new Font(regular, 8.2f, Font.NORMAL, TEXT_MUTED);
            this.mutedTiny = new Font(regular, 7.2f, Font.NORMAL, TEXT_MUTED);
            this.highlightAmount = new Font(bold, 10.5f, Font.NORMAL, FOREST);
        }

        private String txt(String input) {
            if (input == null) {
                return "";
            }
            if (unicodeSupported) {
                return input;
            }
            String normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace('đ', 'd')
                .replace('Đ', 'D');
            return normalized;
        }
    }
}
