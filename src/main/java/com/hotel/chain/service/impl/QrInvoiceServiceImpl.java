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
import com.hotel.chain.service.I18nTextService;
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

    private final I18nTextService i18nTextService;

    public QrInvoiceServiceImpl(I18nTextService i18nTextService) {
        this.i18nTextService = i18nTextService;
    }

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
        boolean en = i18nTextService.isEn();
        PdfFontBundle fonts = loadPdfFonts();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 34, 34, 32, 32);
            PdfWriter.getInstance(document, out);
            document.open();

            addHeaderBanner(document, booking, invoice, fonts, en);
            addInfoSummary(document, booking, invoice, fonts, en);
            addRoomsTable(document, booking, fonts, en);
            addFinancialSummary(document, booking, invoice, fonts, en);
            addPaymentsHistory(document, payments, fonts, en);
            addQrVerificationFooter(document, booking, baseUrl, fonts, en);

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
        PdfFontBundle fonts,
        boolean en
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

        Paragraph rightKicker = new Paragraph(
            fonts.txt(en ? "ONLINE STAY STATEMENT" : "CHỨNG TỪ LƯU TRÚ TRỰC TUYẾN"),
            fonts.bannerSub
        );
        rightKicker.setAlignment(Element.ALIGN_RIGHT);
        rightKicker.setLeading(10f);
        right.addElement(rightKicker);

        Paragraph docTitle = new Paragraph(
            fonts.txt(en ? "E-INVOICE" : "HÓA ĐƠN ĐIỆN TỬ"),
            fonts.bannerTitleRight
        );
        docTitle.setAlignment(Element.ALIGN_RIGHT);
        docTitle.setLeading(17f);
        docTitle.setSpacingBefore(3f);
        right.addElement(docTitle);

        String docCode = invoice != null && StringUtils.hasText(invoice.getInvoiceNumber())
            ? invoice.getInvoiceNumber()
            : "BK-" + booking.getBookingCode();
        Paragraph docNumber = new Paragraph(
            fonts.txt((en ? "Invoice No.: " : "Số hóa đơn: ") + docCode + "  |  " + DATE_TIME_FMT.format(LocalDateTime.now())),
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
        PdfFontBundle fonts,
        boolean en
    ) throws DocumentException {
        PdfPTable grid = new PdfPTable(new float[]{49f, 2f, 49f});
        grid.setWidthPercentage(100);
        grid.setSpacingAfter(13f);

        PdfPCell customerCell = borderedCardCell(IVORY);
        customerCell.addElement(cardHeader(en ? "GUEST INFORMATION" : "THÔNG TIN KHÁCH HÀNG", fonts));
        PdfPTable custKv = createKeyValueTable();
        addKeyValueRow(custKv, en ? "Booking Code" : "Mã đặt phòng", booking.getBookingCode(), fonts);
        addKeyValueRow(custKv, en ? "Booking Status" : "Trạng thái đơn",
            i18nTextService.bookingStatus(booking.getStatus(), booking.getStatusLabel(), en), fonts);
        addKeyValueRow(custKv, en ? "Guest Name" : "Khách lưu trú", safeStr(booking.getCustomerName()), fonts);
        addKeyValueRow(custKv, en ? "Phone Number" : "Số điện thoại", safeStr(booking.getCustomerPhone()), fonts);
        addKeyValueRow(custKv, "Email", safeStr(booking.getCustomerEmail()), fonts);
        if (invoice != null) {
            addKeyValueRow(custKv, en ? "Invoice Status" : "Hóa đơn",
                i18nTextService.invoiceStatus(invoice.getStatus(), en), fonts);
        }
        customerCell.addElement(custKv);
        grid.addCell(customerCell);

        PdfPCell spacerCell = new PdfPCell();
        spacerCell.setBorder(Rectangle.NO_BORDER);
        spacerCell.setBackgroundColor(Color.WHITE);
        grid.addCell(spacerCell);

        PdfPCell stayCell = borderedCardCell(IVORY);
        stayCell.addElement(cardHeader(en ? "PROPERTY & ITINERARY" : "CHI NHÁNH VÀ LỊCH TRÌNH", fonts));
        PdfPTable stayKv = createKeyValueTable();
        addKeyValueRow(stayKv, en ? "Property" : "Chi nhánh",
            safeStr(i18nTextService.branchName(booking.getBranchName(), en)), fonts);
        addKeyValueRow(stayKv, en ? "Address" : "Địa chỉ",
            safeStr(i18nTextService.address(booking.getBranchAddress(), en)), fonts);
        addKeyValueRow(stayKv, "Hotline", safeStr(booking.getBranchPhone()), fonts);
        String checkInStr = booking.getCheckInDate() != null
            ? DATE_FMT.format(booking.getCheckInDate()) + (en ? " (from 14:00)" : " (từ 14:00)")
            : "-";
        String checkOutStr = booking.getCheckOutDate() != null
            ? DATE_FMT.format(booking.getCheckOutDate()) + (en ? " (before 12:00)" : " (trước 12:00)")
            : "-";
        long stayNights = Math.max(1L, booking.getTotalNights());
        String stayUnit = en ? (stayNights == 1L ? " night" : " nights") : " đêm";
        addKeyValueRow(stayKv, en ? "Check-in" : "Nhận phòng", checkInStr, fonts);
        addKeyValueRow(stayKv, en ? "Check-out" : "Trả phòng", checkOutStr, fonts);
        addKeyValueRow(stayKv, en ? "Length of Stay" : "Thời gian lưu trú", stayNights + stayUnit, fonts);
        stayCell.addElement(stayKv);
        grid.addCell(stayCell);

        document.add(grid);
    }

    private void addRoomsTable(Document document, OnlineBookingResponseDTO booking, PdfFontBundle fonts, boolean en) throws DocumentException {
        document.add(sectionHeading(en ? "ACCOMMODATION DETAILS" : "CHI TIẾT PHÒNG LƯU TRÚ", fonts));

        PdfPTable table = new PdfPTable(new float[]{14f, 34f, 26f, 8f, 18f});
        table.setWidthPercentage(100);
        table.setSpacingAfter(12f);

        addHeaderCell(table, fonts.txt(en ? "Room" : "Phòng"), Element.ALIGN_LEFT, fonts);
        addHeaderCell(table, fonts.txt(en ? "Room Type" : "Hạng phòng"), Element.ALIGN_LEFT, fonts);
        addHeaderCell(table, fonts.txt(en ? "Stay Dates" : "Lưu trú"), Element.ALIGN_LEFT, fonts);
        addHeaderCell(table, fonts.txt(en ? "Nights" : "Đêm"), Element.ALIGN_CENTER, fonts);
        addHeaderCell(table, fonts.txt(en ? "Amount" : "Thành tiền"), Element.ALIGN_RIGHT, fonts);

        String rangeJoiner = en ? " to " : " đến ";
        List<BookedRoomItemDTO> items = booking.getBookedItems();
        if (items != null && !items.isEmpty()) {
            int rowIdx = 0;
            for (BookedRoomItemDTO item : items) {
                Color rowBg = (rowIdx++ % 2 == 1) ? IVORY_ALT : Color.WHITE;
                addBodyCell(table, fonts.txt((en ? "Room " : "Phòng ") + safeStr(item.getRoomNumber())), Element.ALIGN_LEFT, fonts.bodyBold, rowBg);
                addBodyCell(table, fonts.txt(safeStr(i18nTextService.roomName(item.getRoomTypeName(), en))), Element.ALIGN_LEFT, fonts.body, rowBg);
                String stayRange = (item.getCheckInDate() != null ? DATE_FMT.format(item.getCheckInDate()) : "")
                    + rangeJoiner
                    + (item.getCheckOutDate() != null ? DATE_FMT.format(item.getCheckOutDate()) : "");
                addBodyCell(table, fonts.txt(stayRange), Element.ALIGN_LEFT, fonts.bodySmall, rowBg);
                addBodyCell(table, fonts.txt(String.valueOf(Math.max(1L, item.getTotalNights()))), Element.ALIGN_CENTER, fonts.body, rowBg);
                addBodyCell(table, fonts.txt(formatVnd(item.getLineTotal(), en)), Element.ALIGN_RIGHT, fonts.bodyBold, rowBg);
            }
        } else {
            addBodyCell(table, fonts.txt("-"), Element.ALIGN_LEFT, fonts.body, Color.WHITE);
            addBodyCell(table, fonts.txt(safeStr(i18nTextService.roomName(booking.getRoomTypeName(), en))), Element.ALIGN_LEFT, fonts.body, Color.WHITE);
            String stayRange = (booking.getCheckInDate() != null ? DATE_FMT.format(booking.getCheckInDate()) : "")
                + rangeJoiner
                + (booking.getCheckOutDate() != null ? DATE_FMT.format(booking.getCheckOutDate()) : "");
            addBodyCell(table, fonts.txt(stayRange), Element.ALIGN_LEFT, fonts.bodySmall, Color.WHITE);
            addBodyCell(table, fonts.txt(String.valueOf(Math.max(1L, booking.getTotalNights()))), Element.ALIGN_CENTER, fonts.body, Color.WHITE);
            addBodyCell(table, fonts.txt(formatVnd(booking.getTotalAmount(), en)), Element.ALIGN_RIGHT, fonts.bodyBold, Color.WHITE);
        }

        document.add(table);
    }

    private void addFinancialSummary(
        Document document,
        OnlineBookingResponseDTO booking,
        Invoice invoice,
        PdfFontBundle fonts,
        boolean en
    ) throws DocumentException {
        document.add(sectionHeading(en ? "PAYMENT & INVOICE SUMMARY" : "TỔNG KẾT THANH TOÁN VÀ HÓA ĐƠN", fonts));

        PdfPTable table = new PdfPTable(new float[]{70f, 30f});
        table.setWidthPercentage(100);
        table.setSpacingAfter(12f);

        if (invoice != null) {
            addSummaryRow(table, en ? "Room Charge" : "Tiền phòng theo đơn giá", formatVnd(invoice.getRoomCharge(), en), false, fonts);
            if (isPositive(invoice.getServiceCharge())) {
                addSummaryRow(table, en ? "On-site & Add-on Services" : "Phí dịch vụ phát sinh tại chi nhánh", formatVnd(invoice.getServiceCharge(), en), false, fonts);
            }
            if (isPositive(invoice.getDiscountAmount())) {
                addSummaryRow(table, en ? "Member & Points Discount" : "Ưu đãi hạng thành viên và điểm thưởng", "-" + formatVnd(invoice.getDiscountAmount(), en), false, fonts);
            }
            if (isPositive(invoice.getServiceCreditApplied())) {
                addSummaryRow(table, en ? "Service Credit Applied" : "Credit dịch vụ đã khấu trừ", "-" + formatVnd(invoice.getServiceCreditApplied(), en), false, fonts);
            }
            addSummaryRow(table, en ? "Total After Discounts" : "Tổng giá trị sau ưu đãi", formatVnd(invoice.getTotalAmount(), en), false, fonts);
            addSummaryRow(table, en ? "Prepaid Deposit Paid" : "Khoản đã thanh toán trước", formatVnd(invoice.getDepositDeducted(), en), false, fonts);
            addSummaryRow(table, en ? "Remaining Balance Due" : "Số tiền còn lại cần thanh toán", formatVnd(invoice.getRemainingAmount(), en), true, fonts);
        } else {
            BigDecimal total = safeAmount(booking.getTotalAmount());
            BigDecimal paid = safeAmount(booking.getDepositAmount());
            BigDecimal remaining = total.subtract(paid).max(BigDecimal.ZERO);
            addSummaryRow(table, en ? "Total Booking Value" : "Tổng giá trị đơn đặt phòng", formatVnd(total, en), false, fonts);
            String paidLabel = booking.getStatus() != null && "PENDING".equals(booking.getStatus().name())
                ? (en ? "Advance Deposit (Pending)" : "Khoản thanh toán trước (chờ hoàn tất)")
                : (en ? "Prepaid Deposit Paid" : "Khoản đã thanh toán trước");
            addSummaryRow(table, paidLabel, formatVnd(paid, en), false, fonts);
            addSummaryRow(table, en ? "Estimated Balance Due at Check-out" : "Còn lại dự kiến khi trả phòng", formatVnd(remaining, en), true, fonts);
        }

        document.add(table);
    }

    private void addPaymentsHistory(Document document, List<Payment> payments, PdfFontBundle fonts, boolean en) throws DocumentException {
        if (payments == null || payments.isEmpty()) {
            return;
        }
        document.add(sectionHeading(en ? "PAYMENT HISTORY" : "LỊCH SỬ GIAO DỊCH", fonts));

        PdfPTable table = new PdfPTable(new float[]{19f, 18f, 13f, 22f, 13f, 15f});
        table.setWidthPercentage(100);
        table.setSpacingAfter(12f);

        addHeaderCell(table, fonts.txt(en ? "Time" : "Thời gian"), Element.ALIGN_LEFT, fonts);
        addHeaderCell(table, fonts.txt(en ? "Transaction Type" : "Loại giao dịch"), Element.ALIGN_LEFT, fonts);
        addHeaderCell(table, fonts.txt(en ? "Method" : "Phương thức"), Element.ALIGN_LEFT, fonts);
        addHeaderCell(table, fonts.txt(en ? "Reference" : "Mã giao dịch"), Element.ALIGN_LEFT, fonts);
        addHeaderCell(table, fonts.txt(en ? "Status" : "Trạng thái"), Element.ALIGN_CENTER, fonts);
        addHeaderCell(table, fonts.txt(en ? "Amount" : "Số tiền"), Element.ALIGN_RIGHT, fonts);

        int rowIdx = 0;
        for (Payment p : payments) {
            Color rowBg = (rowIdx++ % 2 == 1) ? IVORY_ALT : Color.WHITE;
            String timeStr = p.getPaymentTime() != null ? DATE_TIME_FMT.format(p.getPaymentTime()) : "-";
            addBodyCell(table, fonts.txt(timeStr), Element.ALIGN_LEFT, fonts.bodySmall, rowBg);
            addBodyCell(table, fonts.txt(i18nTextService.transactionType(p.getTransactionType(), en)), Element.ALIGN_LEFT, fonts.bodySmall, rowBg);
            addBodyCell(table, fonts.txt(i18nTextService.paymentMethod(p.getPaymentMethod(), en)), Element.ALIGN_LEFT, fonts.bodySmall, rowBg);
            addBodyCell(table, fonts.txt(formatDisplayTxCode(p.getTransactionCode())), Element.ALIGN_LEFT, fonts.bodySmall, rowBg);
            addBodyCell(table, fonts.txt(i18nTextService.paymentStatus(p.getPaymentStatus(), en)), Element.ALIGN_CENTER, fonts.bodySmall, rowBg);
            addBodyCell(table, fonts.txt(formatVnd(p.getAmount(), en)), Element.ALIGN_RIGHT, fonts.bodyBold, rowBg);
        }

        document.add(table);
    }

    private void addQrVerificationFooter(
        Document document,
        OnlineBookingResponseDTO booking,
        String baseUrl,
        PdfFontBundle fonts,
        boolean en
    ) throws DocumentException, IOException {
        String lookupUrl = buildLookupUrl(baseUrl, booking.getBookingCode(), booking.getCustomerPhone());
        if (en && !lookupUrl.contains("lang=")) {
            lookupUrl = lookupUrl + (lookupUrl.contains("?") ? "&lang=en" : "?lang=en");
        }
        byte[] qrPng = generateQrPng(lookupUrl, 160);
        Image qrImage = Image.getInstance(qrPng);
        qrImage.scaleAbsolute(82f, 82f);

        PdfPTable footer = new PdfPTable(new float[]{74f, 2f, 24f});
        footer.setWidthPercentage(100);
        footer.setSpacingBefore(4f);

        PdfPCell noteCell = borderedCardCell(IVORY);
        noteCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        noteCell.addElement(cardHeader(en ? "ONLINE INVOICE VERIFICATION" : "TRA CỨU HÓA ĐƠN TRỰC TUYẾN", fonts));
        Paragraph p1 = new Paragraph(
            fonts.txt(en
                ? ("Scan the QR code beside to open online e-invoice verification for booking "
                    + booking.getBookingCode() + ", track stay status, and re-download your PDF anytime.")
                : ("Quý khách có thể quét mã QR bên cạnh để mở nhanh trang tra cứu hóa đơn cho đơn "
                    + booking.getBookingCode() + ", kiểm tra trạng thái lưu trú và tải lại bản PDF bất cứ lúc nào.")),
            fonts.bodySmall
        );
        p1.setLeading(12.5f);
        p1.setSpacingBefore(4f);
        noteCell.addElement(p1);

        Paragraph p2 = new Paragraph(
            fonts.txt(en
                ? "Stay Policy: Check-in from 14:00, check-out before 12:00. Free cancellation and 100% deposit refund up to 48 hours before 14:00 check-in."
                : "Chính sách lưu trú: Nhận phòng từ 14:00, trả phòng trước 12:00. Hỗ trợ hủy miễn phí và hoàn khoản trả trước 48 giờ trước giờ nhận phòng 14:00."),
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
        Paragraph qrCaption = new Paragraph(
            fonts.txt(en ? "Scan to verify invoice" : "Quét để tra cứu hóa đơn"),
            fonts.mutedTiny
        );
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

    private String formatVnd(BigDecimal amount, boolean en) {
        BigDecimal safe = safeAmount(amount);
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMaximumFractionDigits(0);
        return nf.format(safe) + (en ? " VND" : " đ");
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
