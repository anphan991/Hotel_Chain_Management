package com.hotel.chain.service;

import com.hotel.chain.entity.enums.LoyaltyTransactionType;

import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.InvoiceStatus;
import com.hotel.chain.entity.enums.PaymentMethod;
import com.hotel.chain.entity.enums.PaymentStatus;
import com.hotel.chain.entity.enums.TransactionType;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shared localization helper for catalog entities, booking/invoice statuses,
 * and system-generated booking notes across Thymeleaf views, PDF invoices, emails, and notifications.
 */
@Service("i18n")
public class I18nTextService {

    private static final Pattern FLEXIBLE_HOURS_PATTERN =
        Pattern.compile("Nhận/trả phòng linh hoạt \\(\\+(\\d+) giờ\\)");
    private static final Pattern SERVICE_CREDIT_PATTERN =
        Pattern.compile("Áp dụng ([0-9.,]+) đ Credit dịch vụ");
    private static final Pattern CANCEL_AT_PATTERN =
        Pattern.compile("Hủy lúc (\\d{4}-\\d{2}-\\d{2})T(\\d{2}:\\d{2}:\\d{2})(?:\\.\\d+)? \\(([^)]+)\\)\\.");
    private static final Pattern REFUND_ELIGIBLE_NOTE_PATTERN =
        Pattern.compile("Đủ điều kiện hoàn khoản trả trước \\(([^)]+)\\)\\.");

    private static final Map<String, String> CITY_EN = Map.ofEntries(
        Map.entry("Hà Nội", "Ha Noi"),
        Map.entry("Đà Nẵng", "Da Nang"),
        Map.entry("TP. Hồ Chí Minh", "Ho Chi Minh City"),
        Map.entry("TP.HCM", "Ho Chi Minh City"),
        Map.entry("Sài Gòn", "Ho Chi Minh City")
    );

    private static final Map<String, String> BRANCH_DESC_EN_BY_CODE = Map.of(
        "CN-HANOI",
        "A heritage-inspired boutique hotel in the heart of Hoan Kiem, harmonizing serene Eastern aesthetics with the timeless charm of Hoan Kiem Lake.",
        "CN-DANANG",
        "An eco-coastal sanctuary nestled along My Khe Beach, pairing natural timber-and-stone Pool Villas with an Infinity Pool and secluded Wellness Spa.",
        "CN-SAIGON",
        "A benchmark urban City Residence in District 1 featuring an elevated Executive Lounge with panoramic Saigon River views."
    );

    private static final Map<String, String> ROOM_DESC_EN_BY_CODE = Map.of(
        "HN-STD",
        "Warm guest room crafted with handcrafted oak furnishings, natural daylight, and a quiet workspace.",
        "HN-DLX",
        "Deluxe room featuring a Private Terrace overlooking Ha Noi Old Quarter and a relaxing soaking bathtub.",
        "HN-SUI",
        "Spacious suite with a separate living parlor, king-sized bed, and exclusive Executive Lounge access.",
        "DN-SUP",
        "Bayside room overlooking My Khe Beach with a sunlit balcony and breezy open-plan sanctuary design.",
        "DN-VIL",
        "Secluded beachfront pool villa featuring a private infinity pool, organic garden, and 24/7 Private Butler service.",
        "SG-DLX",
        "High-floor Premier room with floor-to-ceiling Saigon River skyline views and an executive workspace.",
        "SG-SUI",
        "Contemporary diplomatic suite in the heart of District 1 with a private parlor and Executive Lounge privileges."
    );

    private static final Map<String, String> AMENITY_NAME_EN = Map.ofEntries(
        Map.entry("Wifi tốc độ cao", "High-Speed Wi-Fi"),
        Map.entry("High-speed Wi-Fi", "High-Speed Wi-Fi"),
        Map.entry("Smart TV 55 inch", "55-inch Smart TV"),
        Map.entry("Điều hòa 2 chiều", "Climate Control"),
        Map.entry("Climate Control", "Climate Control"),
        Map.entry("Bồn tắm nằm cao cấp", "Soaking Bathtub"),
        Map.entry("Stone Bathtub", "Stone Bathtub"),
        Map.entry("Minibar & Tủ lạnh", "Minibar & Fridge"),
        Map.entry("Minibar cùng Máy pha cà phê", "Minibar & Coffee Maker"),
        Map.entry("Minibar / Espresso", "Minibar / Espresso"),
        Map.entry("Ban công ngắm cảnh", "Scenic Balcony"),
        Map.entry("Private Terrace", "Private Terrace")
    );

    private static final Map<String, String> AMENITY_DESC_EN_BY_CODE = Map.of(
        "WIFI", "Complimentary high-speed fiber-optic Wi-Fi across the entire sanctuary.",
        "TV", "4K Smart TV entertainment system with international channels and streaming.",
        "AIR_CON", "Dual-zone climate control with fresh air filtration.",
        "BATHTUB", "Architectural soaking bathtub designed for peaceful relaxation.",
        "MINIBAR", "Curated minibar selection with espresso machine and herbal teas.",
        "BALCONY", "Private balcony overlooking the bay or city skyline."
    );

    private static final Map<String, String> SERVICE_NAME_EN = Map.ofEntries(
        Map.entry("Ăn sáng Buffet", "Buffet Breakfast"),
        Map.entry("Buffet sáng quốc tế (thêm khách)", "International Buffet Breakfast (Extra Guest)"),
        Map.entry("Xe đưa đón sân bay", "Airport Shuttle"),
        Map.entry("Xe riêng đưa đón sân bay", "Private Airport Transfer"),
        Map.entry("Xe đón sân bay Nội Bài", "Noi Bai Airport Pickup"),
        Map.entry("Nước suối", "Mineral Water"),
        Map.entry("Nước suối Lavie 500ml", "Lavie Mineral Water 500ml"),
        Map.entry("Nước suối khoáng Lavie 500ml", "Lavie Mineral Water 500ml"),
        Map.entry("Giặt ủi", "Laundry Service"),
        Map.entry("Giặt ủi quần áo", "Laundry Service"),
        Map.entry("Giặt ủi trang phục lấy trong ngày", "Same-Day Laundry Service"),
        Map.entry("Bia Heineken (lon)", "Heineken Beer (can)"),
        Map.entry("Massage toàn thân 60p", "60-Min Full Body Massage"),
        Map.entry("Massage thảo dược toàn thân 60 phút", "60-Min Herbal Full-Body Massage"),
        Map.entry("Bố trí giường phụ (Extra Bed)", "In-Room Extra Bed Setup"),
        Map.entry("Trang trí phòng kỷ niệm và Hoa tươi", "Romantic Floral Celebration Setup"),
        Map.entry("Trang trí phòng kỷ niệm & Hoa tươi", "Romantic Floral Celebration Setup"),
        Map.entry("Gia hạn trả phòng muộn đến 16:00", "Late Check-Out Until 16:00"),
        Map.entry("Coca-cola", "Coca-Cola"),
        Map.entry("Coca-Cola Minibar", "Coca-Cola Minibar")
    );

    private static final Map<String, String> SERVICE_UNIT_EN = Map.ofEntries(
        Map.entry("suất", "serving"),
        Map.entry("lượt", "trip"),
        Map.entry("buổi", "session"),
        Map.entry("bộ", "set"),
        Map.entry("đêm", "night"),
        Map.entry("gói", "package"),
        Map.entry("lon", "can"),
        Map.entry("chai", "bottle"),
        Map.entry("lần", "time")
    );

    public boolean isEn() {
        return isEn(LocaleContextHolder.getLocale());
    }

    public String loyaltyTxType(LoyaltyTransactionType type) {
        return loyaltyTxType(type, isCurrentLocaleEn());
    }

    public String loyaltyTxType(LoyaltyTransactionType type, boolean en) {
        if (type == null) {
            return "";
        }
        if (!en) {
            return type.getLabel();
        }
        return switch (type) {
            case EARN -> "Stay Points Earned";
            case SEASONAL_BONUS -> "Peak Season Bonus Points";
            case REDEEM -> "Points Redeemed for Room Discount";
            case REFUND -> "Points Refunded on Hold Cancellation";
            case ADJUST -> "Admin Points Adjustment";
        };
    }

    public String loyaltyTxDesc(String rawDesc) {
        return loyaltyTxDesc(rawDesc, isCurrentLocaleEn());
    }

    public String loyaltyTxDesc(String rawDesc, boolean en) {
        if (!en || !StringUtils.hasText(rawDesc)) {
            return rawDesc;
        }
        String text = rawDesc.trim();
        java.util.regex.Matcher m;
        if ((m = java.util.regex.Pattern.compile("^Điểm tích lũy hội viên (.+) từ các kỳ lưu trú trước$").matcher(text)).matches()) {
            return "Accumulated " + m.group(1) + " loyalty points from previous stays";
        }
        if ((m = java.util.regex.Pattern.compile("^Đổi (\\d+) điểm trừ trực tiếp vào đơn (.+)$").matcher(text)).matches()) {
            return "Redeemed " + m.group(1) + " points directly toward booking " + m.group(2);
        }
        if ((m = java.util.regex.Pattern.compile("^Hoàn điểm do khách hủy đơn (.+)$").matcher(text)).matches()) {
            return "Points refunded due to guest cancellation of booking " + m.group(1);
        }
        if ((m = java.util.regex.Pattern.compile("^Hoàn điểm do hủy toàn bộ phòng trong đơn (.+)$").matcher(text)).matches()) {
            return "Points refunded due to full room cancellation on booking " + m.group(1);
        }
        if ((m = java.util.regex.Pattern.compile("^Hoàn điểm do tổng tiền phòng thay đổi dưới mức điểm đã quy đổi trên đơn (.+)$").matcher(text)).matches()) {
            return "Points refunded after revised room total fell below redeemed points on booking " + m.group(1);
        }
        if ((m = java.util.regex.Pattern.compile("^Hoàn điểm sau khi kết thúc thời gian giữ phòng ưu tiên 15 phút cho đơn (.+)$").matcher(text)).matches()) {
            return "Points refunded after 15-minute priority hold expired for booking " + m.group(1);
        }
        if ((m = java.util.regex.Pattern.compile("^Hoàn điểm từ đơn (.+)$").matcher(text)).matches()) {
            return "Points refunded from booking " + m.group(1);
        }
        if ((m = java.util.regex.Pattern.compile("^Tích điểm hoàn tất lưu trú đơn (.+)$").matcher(text)).matches()) {
            return "Stay points earned upon completion of booking " + m.group(1);
        }
        if ((m = java.util.regex.Pattern.compile("^Điểm thưởng mùa cao điểm cho đơn (.+)$").matcher(text)).matches()) {
            return "Peak season bonus points for booking " + m.group(1);
        }
        return text;
    }

    public static boolean isCurrentLocaleEn() {
        Locale locale = LocaleContextHolder.getLocale();
        return locale != null && locale.getLanguage().toLowerCase(Locale.ROOT).startsWith("en");
    }

    public boolean isEn(Locale locale) {
        if (locale == null) {
            return false;
        }
        return locale.getLanguage().toLowerCase(Locale.ROOT).startsWith("en");
    }

    public String city(String rawCity) {
        return city(rawCity, isEn());
    }

    public String city(String rawCity, boolean en) {
        if (!en || !StringUtils.hasText(rawCity)) {
            return rawCity;
        }
        String trimmed = rawCity.trim();
        return CITY_EN.getOrDefault(trimmed, trimmed);
    }

    public String address(String rawAddress) {
        return address(rawAddress, isEn());
    }

    public String address(String rawAddress, boolean en) {
        if (!en || !StringUtils.hasText(rawAddress)) {
            return rawAddress;
        }
        return rawAddress
            .replace("Quận Hoàn Kiếm", "Hoan Kiem District")
            .replace("Quận Sơn Trà", "Son Tra District")
            .replace("Phường Bến Nghé", "Ben Nghe Ward")
            .replace("Hoàn Kiếm", "Hoan Kiem")
            .replace("Sơn Trà", "Son Tra")
            .replace("Quận 1", "District 1")
            .replace("Ngô Quyền", "Ngo Quyen St.")
            .replace("Võ Nguyên Giáp", "Vo Nguyen Giap Blvd.")
            .replace("Lê Duẩn", "Le Duan Blvd.")
            .replace("TP. Hồ Chí Minh", "Ho Chi Minh City")
            .replace("Hà Nội", "Ha Noi")
            .replace("Đà Nẵng", "Da Nang");
    }

    public String branchAddress(String rawAddress, String rawCity) {
        return branchAddress(rawAddress, rawCity, isEn());
    }

    public String branchAddress(String rawAddress, String rawCity, boolean en) {
        String formattedAddr = address(rawAddress, en);
        String formattedCity = city(rawCity, en);
        if (StringUtils.hasText(formattedAddr) && StringUtils.hasText(formattedCity)) {
            return formattedAddr + ", " + formattedCity;
        }
        return StringUtils.hasText(formattedAddr) ? formattedAddr : formattedCity;
    }

    public String branchDesc(String branchCode, String rawDesc) {
        return branchDesc(branchCode, rawDesc, isEn());
    }

    public String branchDesc(String branchCode, String rawDesc, boolean en) {
        if (!en) {
            return rawDesc;
        }
        if (StringUtils.hasText(branchCode)) {
            String mapped = BRANCH_DESC_EN_BY_CODE.get(branchCode.trim().toUpperCase(Locale.ROOT));
            if (mapped != null) {
                return mapped;
            }
        }
        return rawDesc;
    }

    public String roomName(String rawName) {
        return roomName(rawName, isEn());
    }

    public String branchName(String rawBranchName) {
        return branchName(rawBranchName, isEn());
    }

    public String branchName(String rawBranchName, boolean en) {
        return localizeBranchName(rawBranchName, en);
    }

    public static String localizeBranchName(String rawBranchName, boolean en) {
        if (!en || !StringUtils.hasText(rawBranchName)) {
            return rawBranchName;
        }
        return rawBranchName
            .replace("Hà Nội", "Ha Noi")
            .replace("Đà Nẵng", "Da Nang")
            .replace("Sài Gòn", "Saigon")
            .replace("TP. Hồ Chí Minh", "Ho Chi Minh City")
            .replace("TP.HCM", "Ho Chi Minh City");
    }

    public String roomName(String rawName, boolean en) {
        return localizeRoomName(rawName, en);
    }

    public static String localizeRoomName(String rawName, boolean en) {
        if (!en || !StringUtils.hasText(rawName)) {
            return rawName;
        }
        return rawName
            .replace("(Hà Nội)", "(Ha Noi)")
            .replace("(Đà Nẵng)", "(Da Nang)")
            .replace("(TP.HCM)", "(Ho Chi Minh City)")
            .replace("(TP. Hồ Chí Minh)", "(Ho Chi Minh City)");
    }

    public String roomDesc(String typeCode, String rawDesc) {
        return roomDesc(typeCode, rawDesc, isEn());
    }

    public String roomDesc(String typeCode, String rawDesc, boolean en) {
        if (!en) {
            return rawDesc;
        }
        if (StringUtils.hasText(typeCode)) {
            String mapped = ROOM_DESC_EN_BY_CODE.get(typeCode.trim().toUpperCase(Locale.ROOT));
            if (mapped != null) {
                return mapped;
            }
        }
        return rawDesc;
    }

    public String amenityName(String rawName) {
        return amenityName(rawName, isEn());
    }

    public String amenityName(String rawName, boolean en) {
        if (!en || !StringUtils.hasText(rawName)) {
            return rawName;
        }
        String trimmed = rawName.trim();
        return AMENITY_NAME_EN.getOrDefault(trimmed, trimmed);
    }

    public String amenityDesc(String amenityCode, String rawDesc) {
        return amenityDesc(amenityCode, rawDesc, isEn());
    }

    public String amenityDesc(String amenityCode, String rawDesc, boolean en) {
        if (!en) {
            return rawDesc;
        }
        if (StringUtils.hasText(amenityCode)) {
            String mapped = AMENITY_DESC_EN_BY_CODE.get(amenityCode.trim().toUpperCase(Locale.ROOT));
            if (mapped != null) {
                return mapped;
            }
        }
        return rawDesc;
    }

    public String serviceName(String rawName) {
        return serviceName(rawName, isEn());
    }

    public String serviceName(String rawName, boolean en) {
        if (!en || !StringUtils.hasText(rawName)) {
            return rawName;
        }
        String trimmed = rawName.trim();
        return SERVICE_NAME_EN.getOrDefault(trimmed, trimmed);
    }

    public String serviceUnit(String rawUnit) {
        return serviceUnit(rawUnit, null, isEn());
    }

    public String serviceUnit(String rawUnit, String serviceName) {
        return serviceUnit(rawUnit, serviceName, isEn());
    }

    public String serviceUnit(String rawUnit, boolean en) {
        return serviceUnit(rawUnit, null, en);
    }

    public String serviceUnit(String rawUnit, String serviceName, boolean en) {
        if (!en || !StringUtils.hasText(rawUnit)) {
            return rawUnit;
        }
        String trimmed = rawUnit.trim().toLowerCase(Locale.ROOT);
        if (("lượt".equals(trimmed) || "lần".equals(trimmed)) && StringUtils.hasText(serviceName)) {
            String normalizedName = serviceName.trim().toLowerCase(Locale.ROOT);
            if (normalizedName.contains("massage") || normalizedName.contains("spa")) {
                return "session";
            }
        }
        return SERVICE_UNIT_EN.getOrDefault(trimmed, rawUnit);
    }

    public String seasonalName(String rawName) {
        return seasonalName(rawName, isEn());
    }

    public String seasonalName(String rawName, boolean en) {
        if (!en || !StringUtils.hasText(rawName)) {
            return rawName;
        }
        return rawName
            .replace("Mùa lễ hội", "Festive Season")
            .replace("Giá mùa lễ hội", "Festive Season Rate")
            .replace("Mùa cao điểm", "Peak Season");
    }

    public String requestedPerks(String rawPerks) {
        return requestedPerks(rawPerks, isEn());
    }

    public String requestedPerks(String rawPerks, boolean en) {
        if (!en || !StringUtils.hasText(rawPerks)) {
            return rawPerks;
        }
        String result = FLEXIBLE_HOURS_PATTERN.matcher(rawPerks)
            .replaceAll("Flexible check-in/check-out (+$1h)");
        result = result.replace(
            "Ưu tiên nâng hạng phòng miễn phí khi check-in (nếu còn trống)",
            "Priority complimentary room upgrade upon check-in (subject to availability)"
        );
        Matcher creditMatcher = SERVICE_CREDIT_PATTERN.matcher(result);
        StringBuffer sb = new StringBuffer();
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        while (creditMatcher.find()) {
            String digits = creditMatcher.group(1).replaceAll("[.,]", "");
            String formatted = digits;
            try {
                formatted = nf.format(Long.parseLong(digits));
            } catch (NumberFormatException ignored) {
                // Keep original token if non-integer.
            }
            creditMatcher.appendReplacement(sb, Matcher.quoteReplacement("Applied " + formatted + " đ service credit"));
        }
        creditMatcher.appendTail(sb);
        return sb.toString();
    }

    public String bookingNotes(String rawNotes) {
        return bookingNotes(rawNotes, isEn());
    }

    public String bookingNotes(String rawNotes, boolean en) {
        if (!en || !StringUtils.hasText(rawNotes)) {
            return rawNotes;
        }
        Matcher cancelMatcher = CANCEL_AT_PATTERN.matcher(rawNotes);
        StringBuffer sb = new StringBuffer();
        while (cancelMatcher.find()) {
            String reason = "Khách chủ động hủy trực tuyến".equalsIgnoreCase(cancelMatcher.group(3).trim())
                ? "Customer cancelled online"
                : cancelMatcher.group(3);
            String replacement = "Cancelled at " + cancelMatcher.group(1) + " " + cancelMatcher.group(2)
                + " (" + reason + ").";
            cancelMatcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        cancelMatcher.appendTail(sb);

        String result = REFUND_ELIGIBLE_NOTE_PATTERN.matcher(sb.toString())
            .replaceAll("Eligible for prepaid deposit refund ($1).");

        return result
            .replace(
                "Hủy trong vòng 48 giờ trước giờ nhận phòng, không áp dụng hoàn khoản trả trước.",
                "Cancelled within 48 hours before check-in; prepaid deposit is non-refundable."
            )
            .replace(
                "Đơn chưa xác nhận dịch vụ, đã hủy theo yêu cầu.",
                "Unconfirmed booking cancelled per request."
            )
            .replace(
                "Phiên giữ phòng ưu tiên 15 phút vừa khép lại.",
                "15-minute priority hold expired."
            )
            .replace(
                "Đơn đã hoàn tất trả phòng mẫu phục vụ kiểm thử đánh giá sau lưu trú (CUST04).",
                "Sample checked-out booking for post-stay review testing (CUST04)."
            );
    }

    public String bookingStatus(BookingStatus status, String fallbackLabel) {
        return bookingStatus(status, fallbackLabel, isEn());
    }

    public String bookingStatus(BookingStatus status, String fallbackLabel, boolean en) {
        if (status == null) {
            return StringUtils.hasText(fallbackLabel) ? fallbackLabel : "-";
        }
        return switch (status) {
            case PENDING -> en ? "Pending Payment Confirmation" : "Chờ xác nhận thanh toán";
            case CONFIRMED -> en ? "Booking Confirmed" : "Đã xác nhận đặt phòng";
            case CHECKED_IN -> en ? "Checked In" : "Đang lưu trú";
            case CHECKED_OUT -> en ? "Stay Completed" : "Đã hoàn tất trả phòng";
            case CANCELLED -> en ? "Cancelled" : "Đã hủy";
        };
    }

    public String reviewStatus(String status, String fallbackLabel) {
        return reviewStatus(status, fallbackLabel, isEn());
    }

    public String reviewStatus(String status, String fallbackLabel, boolean en) {
        if (!en) {
            return StringUtils.hasText(fallbackLabel) ? fallbackLabel : status;
        }
        if ("APPROVED".equalsIgnoreCase(status)) {
            return "Published";
        }
        if ("REJECTED".equalsIgnoreCase(status)) {
            return "Rejected";
        }
        if ("PENDING".equalsIgnoreCase(status)) {
            return "Pending Admin Approval";
        }
        return fallbackLabel;
    }

    public String invoiceStatus(InvoiceStatus status, boolean en) {
        if (status == null) {
            return en ? "Not Issued" : "Chưa phát hành";
        }
        return switch (status) {
            case UNPAID -> en ? "Unpaid" : "Chưa thanh toán";
            case PARTIALLY_PAID -> en ? "Partially Paid" : "Đã thanh toán một phần";
            case PAID -> en ? "Paid in Full" : "Đã thanh toán đầy đủ";
            case CANCELLED -> en ? "Cancelled" : "Đã hủy";
        };
    }

    public String provisionalInvoiceStatus(boolean en) {
        return en ? "Estimated from Booking" : "Tạm tính theo đơn đặt phòng";
    }

    public String transactionType(TransactionType type, boolean en) {
        if (type == null) {
            return "-";
        }
        return switch (type) {
            case DEPOSIT -> en ? "Advance Deposit" : "Thanh toán trước";
            case FINAL_PAYMENT -> en ? "Final Settlement" : "Quyết toán trả phòng";
            case REFUND -> en ? "Refund" : "Hoàn khoản";
        };
    }

    public String paymentMethod(PaymentMethod method, boolean en) {
        if (method == null) {
            return "-";
        }
        return switch (method) {
            case CASH -> en ? "Cash" : "Tiền mặt";
            case BANK_TRANSFER -> en ? "Bank Transfer" : "Chuyển khoản";
            case CREDIT_CARD -> en ? "Credit Card" : "Thẻ tín dụng";
            case PAYOS -> "VietQR";
        };
    }

    public String paymentStatus(PaymentStatus status, boolean en) {
        if (status == null) {
            return "-";
        }
        return switch (status) {
            case SUCCESS -> en ? "Succeeded" : "Thành công";
            case FAILED -> en ? "Failed" : "Thất bại";
            case PENDING -> en ? "Processing" : "Đang xử lý";
        };
    }
}
