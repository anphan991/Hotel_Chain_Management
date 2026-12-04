package com.hotel.chain.chatbot;

import com.hotel.chain.dto.request.ChatbotRequest;
import com.hotel.chain.dto.request.RoomSearchFilterRequest;
import com.hotel.chain.dto.response.BranchSummaryDTO;
import com.hotel.chain.dto.response.ChatbotResponse;
import com.hotel.chain.dto.response.ChatbotRoomSuggestionDTO;
import com.hotel.chain.dto.response.HotelServiceResponse;
import com.hotel.chain.dto.response.RoomTypeSearchResultDTO;
import com.hotel.chain.service.HotelServiceCatalogService;
import com.hotel.chain.service.RoomSearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class HotelChatbotService {

    private static final Pattern GUEST_COUNT_PATTERN = Pattern.compile("(\\d+)\\s*(nguoi|khach)");
    private static final Pattern MILLION_PRICE_PATTERN = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(trieu|tr)\\b");

    private final GeminiClient geminiClient;
    private final RoomSearchService roomSearchService;
    private final HotelServiceCatalogService serviceCatalogService;
    private final ChatbotGuardrail chatbotGuardrail;

    public ChatbotResponse processUserMessage(ChatbotRequest request) {
        long startTime = System.currentTimeMillis();
        String rawMessage = request.getMessage().trim();

        // Lớp 1: Chặn sớm các câu hỏi ngoài phạm vi (code C++/Python/giải toán) & Prompt Injection
        if (chatbotGuardrail.isBlockedInput(rawMessage)) {
            log.info("ChatbotGuardrail đã chặn tin nhắn ngoài phạm vi/injection.");
            return ChatbotResponse.builder()
                .reply(ChatbotGuardrail.OFF_TOPIC_REPLY)
                .quickReplies(List.of("Tìm phòng ở Đà Nẵng", "Giờ nhận & trả phòng?", "Chính sách hoàn cọc 48h"))
                .responseTimeMs(System.currentTimeMillis() - startTime)
                .build();
        }

        String normalized = normalizeVietnamese(rawMessage);

        List<BranchSummaryDTO> activeBranches = roomSearchService.getActiveBranches(null);
        BranchSummaryDTO matchedBranch = detectBranch(normalized, activeBranches);

        boolean askingPolicy = isPolicyIntent(normalized);
        boolean askingService = isServiceIntent(normalized);
        boolean askingRoom = !askingPolicy && (isRoomSearchIntent(normalized) || matchedBranch != null);

        List<ChatbotRoomSuggestionDTO> suggestedRooms = new ArrayList<>();
        StringBuilder ctx = new StringBuilder();

        if (!activeBranches.isEmpty()) {
            ctx.append("Danh sách chi nhánh UTEHotel đang hoạt động:\n");
            for (BranchSummaryDTO b : activeBranches) {
                ctx.append(String.format("- %s (%s) - %s sao, địa chỉ: %s, hotline: %s, giá từ %s VNĐ/đêm%n",
                    b.getBranchName(), b.getCity(), b.getStarRating(), b.getAddress(), b.getPhone(),
                    formatMoney(b.getStartingPrice())));
            }
        }

        if (askingRoom) {
            Integer numGuests = extractGuestCount(normalized);
            BigDecimal maxPrice = extractMaxPrice(normalized);
            LocalDate checkIn = LocalDate.now().plusDays(1);

            RoomSearchFilterRequest filter = RoomSearchFilterRequest.builder()
                .branchId(matchedBranch != null ? matchedBranch.getId() : null)
                .checkIn(checkIn)
                .checkOut(checkIn.plusDays(1))
                .numGuests(numGuests != null ? numGuests : 1)
                .maxPrice(maxPrice)
                .sortBy("price_asc")
                .page(0)
                .size(3)
                .build();

            List<RoomTypeSearchResultDTO> results = new ArrayList<>();
            try {
                Page<RoomTypeSearchResultDTO> page = roomSearchService.searchAvailableRoomTypes(filter);
                results = new ArrayList<>(page.getContent());
            } catch (Exception e) {
                log.warn("Chatbot không tìm được phòng: {}", e.getMessage());
            }
            if (results.isEmpty()) {
                results = new ArrayList<>(roomSearchService.getFeaturedRoomTypes(3));
            }

            if (!results.isEmpty()) {
                ctx.append("\nCác hạng phòng gợi ý (giá tham khảo cho ngày mai):\n");
                for (RoomTypeSearchResultDTO r : results) {
                    BigDecimal price = r.getEffectivePrice() != null ? r.getEffectivePrice() : r.getBasePrice();
                    suggestedRooms.add(ChatbotRoomSuggestionDTO.builder()
                        .id(r.getId())
                        .typeName(r.getTypeName())
                        .branchName(r.getBranchName())
                        .branchCity(r.getBranchCity())
                        .effectivePrice(price)
                        .maxCapacity(r.getMaxCapacity())
                        .areaM2(r.getAreaM2())
                        .availableRoomCount(r.getAvailableRoomCount())
                        .primaryImageUrl(r.getPrimaryImageUrl())
                        .detailUrl("/rooms/" + r.getId())
                        .build());
                    ctx.append(String.format(
                        "- Hạng phòng: %s | Chi nhánh: %s (%s) | Giá: %s VNĐ/đêm | Sức chứa: %s người | Diện tích: %s m² | Còn trống: %d phòng%n",
                        r.getTypeName(), r.getBranchName(), r.getBranchCity(), formatMoney(price),
                        r.getMaxCapacity(), r.getAreaM2() != null ? r.getAreaM2() : "-", r.getAvailableRoomCount()));
                }
            }
        }

        if (askingService) {
            Long targetBranchId = matchedBranch != null
                ? matchedBranch.getId()
                : (!activeBranches.isEmpty() ? activeBranches.get(0).getId() : 1L);
            List<HotelServiceResponse> services = serviceCatalogService.getActiveServicesByBranch(targetBranchId);
            if (!services.isEmpty()) {
                ctx.append("\nDanh mục dịch vụ đang phục vụ:\n");
                services.stream().limit(8).forEach(s -> ctx.append(String.format("- %s (%s): %s VNĐ / %s%n",
                    s.getServiceName(), s.getCategoryName(), formatMoney(s.getUnitPrice()), s.getUnit())));
            }
        }

        String augmentedPrompt = "[DỮ LIỆU HỆ THỐNG THỜI GIAN THỰC]\n" + ctx
            + "\n[CÂU HỎI CỦA QUÝ KHÁCH]\n" + chatbotGuardrail.wrapUserQuerySafely(rawMessage);

        String aiReply = geminiClient.chatWithSystemPrompt(
            HotelKnowledgePrompt.SYSTEM_INSTRUCTION, request.getHistory(), augmentedPrompt);

        // Lớp 4: Kiểm duyệt đầu ra trước khi trả cho khách
        aiReply = chatbotGuardrail.sanitizeOutput(aiReply);

        if (aiReply == null || aiReply.isBlank()) {
            aiReply = buildSmartFallbackReply(normalized, matchedBranch, suggestedRooms, askingService);
        }

        return ChatbotResponse.builder()
            .reply(aiReply)
            .suggestedRooms(suggestedRooms)
            .quickReplies(buildQuickReplies(askingRoom, askingService))
            .responseTimeMs(System.currentTimeMillis() - startTime)
            .build();
    }

    private BranchSummaryDTO detectBranch(String msg, List<BranchSummaryDTO> branches) {
        for (BranchSummaryDTO b : branches) {
            String city = normalizeVietnamese(b.getCity());
            String name = normalizeVietnamese(b.getBranchName());
            if ((!city.isBlank() && msg.contains(city)) || (!name.isBlank() && msg.contains(name))) {
                return b;
            }
        }
        if (msg.contains("sai gon") || msg.contains("tphcm") || msg.contains("hcm") || msg.contains("ho chi minh")) {
            return findByCity(branches, "ho chi minh");
        }
        if (containsWord(msg, "da nang") || containsWord(msg, "dn")) {
            return findByCity(branches, "da nang");
        }
        if (msg.contains("ha noi") || containsWord(msg, "hn")) {
            return findByCity(branches, "ha noi");
        }
        return null;
    }

    private boolean containsWord(String text, String word) {
        return Pattern.compile("(^|\\s)" + Pattern.quote(word) + "(\\s|$|[?.,!])").matcher(text).find();
    }

    private BranchSummaryDTO findByCity(List<BranchSummaryDTO> branches, String cityNorm) {
        return branches.stream()
            .filter(b -> normalizeVietnamese(b.getCity()).contains(cityNorm)
                || normalizeVietnamese(b.getBranchName()).contains(cityNorm))
            .findFirst().orElse(null);
    }

    private boolean isPolicyIntent(String n) {
        return n.contains("nhan phong") || n.contains("tra phong") || n.contains("check in")
            || n.contains("check-in") || n.contains("check out") || n.contains("check-out")
            || n.contains("hoan coc") || n.contains("huy phong") || n.contains("chinh sach")
            || n.contains("quy dinh") || n.contains("tre em");
    }

    private boolean isRoomSearchIntent(String n) {
        return n.contains("phong") || n.contains("villa") || n.contains("suite") || n.contains("deluxe")
            || n.contains("dat phong") || n.contains("gia ") || n.contains("con trong")
            || n.contains("goi y") || n.contains("tim ") || n.contains("chi nhanh");
    }

    private boolean isServiceIntent(String n) {
        return n.contains("dich vu") || n.contains("minibar") || n.contains("giat") || n.contains("spa")
            || n.contains("massage") || n.contains("an sang") || n.contains("buffet")
            || n.contains("dua don") || n.contains("san bay");
    }

    private Integer extractGuestCount(String n) {
        Matcher m = GUEST_COUNT_PATTERN.matcher(n);
        if (m.find()) {
            try {
                return Math.min(Math.max(Integer.parseInt(m.group(1)), 1), 10);
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private BigDecimal extractMaxPrice(String n) {
        Matcher m = MILLION_PRICE_PATTERN.matcher(n);
        if (m.find()) {
            try {
                double millions = Double.parseDouble(m.group(1).replace(",", "."));
                return BigDecimal.valueOf(Math.round(millions * 1_000_000));
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private String buildSmartFallbackReply(String n, BranchSummaryDTO branch,
                                           List<ChatbotRoomSuggestionDTO> rooms, boolean askingService) {
        if (n.contains("nhan phong") || n.contains("tra phong") || n.contains("check in") || n.contains("check-in")
            || n.contains("check out") || n.contains("check-out") || n.contains("gio ")) {
            return "Dạ kính chào Quý khách! Tại hệ thống UTEHotel Collection:\n"
                + "• Giờ nhận phòng (Check-in): Từ 14:00.\n"
                + "• Giờ trả phòng (Check-out): Trước 12:00 trưa.\n"
                + "• Trẻ em dưới 6 tuổi được miễn phí khi ngủ chung giường với bố mẹ.\n"
                + "Quý khách cần em hỗ trợ kiểm tra phòng trống tại chi nhánh nào ạ?";
        }
        if (n.contains("huy") || n.contains("hoan coc") || n.contains("coc") || n.contains("thanh toan")) {
            return "Dạ UTEHotel áp dụng chính sách đặt cọc & hoàn hủy minh bạch:\n"
                + "• Đặt cọc 50% tổng giá trị phòng qua mã VietQR / PayOS (giữ phòng trong 15 phút).\n"
                + "• Hủy trước giờ nhận phòng tối thiểu 48 giờ được hoàn 100% tiền cọc.\n"
                + "• Phần còn lại Quý khách thanh toán tại quầy khi trả phòng ạ.";
        }
        if (n.contains("tre em")) {
            return "Dạ trẻ em dưới 6 tuổi được miễn phí lưu trú khi ngủ chung giường với bố mẹ ạ.";
        }
        if (!rooms.isEmpty()) {
            String location = branch != null ? branch.getBranchName() : "chuỗi UTEHotel Collection";
            return "Dạ em xin gửi Quý khách các hạng phòng nổi bật tại " + location
                + ". Quý khách bấm nút \"Xem phòng\" ở thẻ bên dưới để xem chi tiết và đặt phòng ngay ạ!";
        }
        if (askingService) {
            return "Dạ các chi nhánh UTEHotel đều có Minibar, Buffet sáng, Giặt ủi lấy trong ngày, Spa thư giãn và Xe đưa đón sân bay. Quý khách có thể yêu cầu trực tiếp tại Quầy Lễ Tân ạ!";
        }
        return "Dạ kính chào Quý khách đến với UTEHotel Collection! Em có thể hỗ trợ:\n"
            + "• Gợi ý phòng trống tại Hà Nội, Đà Nẵng, TP. Hồ Chí Minh.\n"
            + "• Giờ nhận/trả phòng (14:00 / 12:00), chính sách trẻ em và hoàn cọc 48h.\n"
            + "• Dịch vụ Minibar, Spa, Giặt ủi và Đưa đón sân bay.\n"
            + "Quý khách đang quan tâm nội dung nào ạ?";
    }

    private List<String> buildQuickReplies(boolean askingRoom, boolean askingService) {
        if (askingRoom) {
            return List.of("Giờ nhận & trả phòng?", "Chính sách hoàn cọc 48h", "Dịch vụ Spa & đưa đón");
        }
        if (askingService) {
            return List.of("Tìm phòng ở Đà Nẵng", "Tìm phòng ở Hà Nội", "Chính sách trẻ em");
        }
        return List.of("Tìm phòng ở Đà Nẵng", "Giờ nhận & trả phòng?", "Chính sách hoàn cọc", "Dịch vụ khách sạn");
    }

    private String normalizeVietnamese(String input) {
        if (input == null) return "";
        String temp = Normalizer.normalize(input, Normalizer.Form.NFD);
        return temp.replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
            .replace('đ', 'd')
            .replace('Đ', 'd')
            .toLowerCase(Locale.ROOT)
            .trim();
    }

    private String formatMoney(BigDecimal amount) {
        if (amount == null) return "0";
        return NumberFormat.getNumberInstance(Locale.US).format(amount.longValue());
    }
}
