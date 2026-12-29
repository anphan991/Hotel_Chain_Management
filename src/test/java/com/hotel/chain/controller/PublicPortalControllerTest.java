package com.hotel.chain.controller;

import com.hotel.chain.dto.request.RoomSearchFilterRequest;
import com.hotel.chain.dto.response.BranchSummaryDTO;
import com.hotel.chain.dto.response.RoomTypeDetailDTO;
import com.hotel.chain.dto.response.RoomTypeSearchResultDTO;
import com.hotel.chain.entity.PriceList;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.exception.InvalidDateRangeException;
import com.hotel.chain.repository.NewsletterSubscriberRepository;
import com.hotel.chain.repository.PriceListRepository;
import com.hotel.chain.repository.RoomTypeRepository;
import com.hotel.chain.service.I18nTextService;
import com.hotel.chain.service.QrInvoiceService;
import com.hotel.chain.service.RoomSearchService;
import com.hotel.chain.service.impl.AsyncEmailSender;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.Cookie;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PublicPortalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RoomSearchService roomSearchService;

    @Autowired
    private NewsletterSubscriberRepository newsletterSubscriberRepository;

    @Autowired
    private RoomTypeRepository roomTypeRepository;

    @Autowired
    private PriceListRepository priceListRepository;

    @Autowired
    private AsyncEmailSender asyncEmailSender;

    @Autowired
    private QrInvoiceService qrInvoiceService;

    @Autowired
    private I18nTextService i18nTextService;

    @Test
    @DisplayName("PUB01: Trang chủ hiển thị danh sách chi nhánh và hạng phòng nổi bật")
    void homePageShouldRenderBranchesAndFeaturedRooms() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(view().name("public/index"))
            .andExpect(model().attributeExists("branches", "featuredRooms", "amenities"));
    }

    @Test
    @DisplayName("UC06 / PUB04: Xem danh sách chi nhánh, tọa độ bản đồ Leaflet, lọc bộ sưu tập và chi tiết chi nhánh")
    void branchPagesShouldRenderAndReturn404WhenNotFound() throws Exception {
        List<BranchSummaryDTO> branches = roomSearchService.getActiveBranches(null);
        assertThat(branches).isNotEmpty();
        BranchSummaryDTO firstBranch = branches.get(0);
        Long branchId = firstBranch.getId();
        assertThat(firstBranch.getLatitude()).isNotNull();
        assertThat(firstBranch.getLongitude()).isNotNull();
        assertThat(firstBranch.getCoordinatesLabel()).isNotBlank();

        mockMvc.perform(get("/branches"))
            .andExpect(status().isOk())
            .andExpect(view().name("public/branches/list"))
            .andExpect(model().attributeExists("branches"));

        mockMvc.perform(get("/branches").param("collection", "sanctuary"))
            .andExpect(status().isOk())
            .andExpect(view().name("public/branches/list"));

        mockMvc.perform(get("/branches/{id}", branchId))
            .andExpect(status().isOk())
            .andExpect(view().name("public/branches/detail"))
            .andExpect(model().attributeExists("branch"));

        mockMvc.perform(get("/branches/{id}", 999999L))
            .andExpect(status().isNotFound());

        // Kiểm tra luồng điều hướng Trải nghiệm từ Trang chủ -> Danh sách chi nhánh lọc theo experience -> Chi tiết chi nhánh
        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("data-exp-key=\"coastal\"")))
            .andExpect(content().string(Matchers.containsString("data-cta-href=\"/branches?experience=coastal\"")))
            .andExpect(content().string(Matchers.containsString("id=\"expParticipatingBranches\"")))
            .andExpect(content().string(Matchers.containsString("__UTE_EXPERIENCE_BRANCHES__")));

        MvcResult coastalRes = mockMvc.perform(get("/branches").param("experience", "coastal"))
            .andExpect(status().isOk())
            .andExpect(view().name("public/branches/list"))
            .andExpect(content().string(Matchers.containsString("UTEHotel Sanctuary Đà Nẵng")))
            .andExpect(content().string(Matchers.containsString("Đang lọc theo trải nghiệm:")))
            .andReturn();
        @SuppressWarnings("unchecked")
        List<BranchSummaryDTO> coastalBranches =
            (List<BranchSummaryDTO>) coastalRes.getModelAndView().getModel().get("branches");
        assertThat(coastalBranches).hasSize(1);
        Long danangId = coastalBranches.get(0).getId();

        mockMvc.perform(get("/branches/{id}", danangId).param("experience", "coastal"))
            .andExpect(status().isOk())
            .andExpect(view().name("public/branches/detail"))
            .andExpect(content().string(Matchers.containsString("id=\"branch-experiences\"")))
            .andExpect(content().string(Matchers.containsString("Đang chọn xem")));

        // Param experience không hợp lệ tự rơi về danh sách đầy đủ, không lỗi 500
        MvcResult unknownExpRes = mockMvc.perform(get("/branches").param("experience", "invalid-exp"))
            .andExpect(status().isOk())
            .andReturn();
        @SuppressWarnings("unchecked")
        List<BranchSummaryDTO> allFromInvalid =
            (List<BranchSummaryDTO>) unknownExpRes.getModelAndView().getModel().get("branches");
        assertThat(allFromInvalid).hasSameSizeAs(branches);
    }

    @Test
    @DisplayName("UC05 / PUB02: Tìm kiếm phòng trống theo ngày, chi nhánh, tính giá mùa vụ và Member Rate (-15%)")
    void searchAvailableRoomsShouldFilterAndCalculateSeasonalPrice() throws Exception {
        List<BranchSummaryDTO> danangBranches = roomSearchService.getActiveBranches("Đà Nẵng");
        assertThat(danangBranches).isNotEmpty();
        Long danangId = danangBranches.get(0).getId();

        RoomType dnSupType = roomTypeRepository.findByBranchId(danangId).stream()
            .filter(r -> "DN-SUP".equals(r.getTypeCode()))
            .findFirst()
            .orElseThrow();
        LocalDate checkIn = LocalDate.now().plusYears(2);
        LocalDate checkOut = checkIn.plusDays(2);
        PriceList seasonalPrice = priceListRepository.save(PriceList.builder()
            .branch(dnSupType.getBranch())
            .roomType(dnSupType)
            .priceName("Festive Season Future Test")
            .startDate(checkIn)
            .endDate(checkOut)
            .price(new BigDecimal("1450000.00"))
            .isActive(true)
            .build());

        try {
            RoomSearchFilterRequest filter = RoomSearchFilterRequest.builder()
                .branchId(danangId)
                .checkIn(checkIn)
                .checkOut(checkOut)
                .numGuests(2)
                .build();

            Page<RoomTypeSearchResultDTO> page = roomSearchService.searchAvailableRoomTypes(filter);
            assertThat(page.getContent()).isNotEmpty();

            RoomTypeSearchResultDTO supRoom = page.getContent().stream()
                .filter(r -> "DN-SUP".equals(r.getTypeCode()))
                .findFirst()
                .orElseThrow();
            assertThat(supRoom.isHasSeasonalPrice()).isTrue();
            assertThat(supRoom.getEffectivePrice()).isEqualByComparingTo(new BigDecimal("1450000.00"));
            assertThat(supRoom.getMemberPrice()).isEqualByComparingTo(new BigDecimal("1233000"));
            assertThat(supRoom.getTotalNights()).isEqualTo(2L);
            assertThat(supRoom.getEstimatedTotalPrice()).isEqualByComparingTo(new BigDecimal("2900000.00"));
            assertThat(supRoom.getRequiredDeposit()).isEqualByComparingTo(new BigDecimal("1450000.00"));

            mockMvc.perform(get("/rooms")
                    .param("branchId", danangId.toString())
                    .param("checkIn", checkIn.toString())
                    .param("checkOut", checkOut.toString())
                    .param("numGuests", "2"))
                .andExpect(status().isOk())
                .andExpect(view().name("public/rooms/list"))
                .andExpect(model().attributeExists("roomPage", "rooms", "filter"));
        } finally {
            priceListRepository.deleteById(seasonalPrice.getId());
        }
    }

    @Test
    @DisplayName("UC05 Exception Flow 2a: Ngày trả phòng nhỏ hơn hoặc bằng ngày nhận phòng báo lỗi")
    void validateDateRangeShouldRejectInvalidDates() throws Exception {
        LocalDate checkIn = LocalDate.now().plusDays(5);
        LocalDate checkOut = LocalDate.now().plusDays(4);

        assertThatThrownBy(() -> roomSearchService.validateDateRange(checkIn, checkOut))
            .isInstanceOf(InvalidDateRangeException.class)
            .hasMessageContaining("Ngày trả phòng phải sau ngày nhận phòng");

        mockMvc.perform(get("/api/public/rooms/search")
                .param("checkIn", checkIn.toString())
                .param("checkOut", checkOut.toString()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"));
    }

    @Test
    @DisplayName("UC07 và UC08: Xem chi tiết loại phòng, tiện nghi và danh sách đánh giá")
    void roomTypeDetailAndReviewsShouldWork() throws Exception {
        List<RoomTypeSearchResultDTO> featured = roomSearchService.getFeaturedRoomTypes(5);
        assertThat(featured).isNotEmpty();
        Long roomTypeId = featured.get(0).getId();

        LocalDate checkIn = LocalDate.now().plusDays(5);
        RoomTypeDetailDTO detail = roomSearchService.getRoomTypeDetail(
            roomTypeId, checkIn, checkIn.plusDays(2), 2
        );
        assertThat(detail.getAmenities()).isNotEmpty();
        assertThat(detail.getImages()).isNotEmpty();

        mockMvc.perform(get("/rooms/{id}", roomTypeId))
            .andExpect(status().isOk())
            .andExpect(view().name("public/rooms/detail"))
            .andExpect(model().attributeExists("roomType", "reviewsPage", "reviews"));

        mockMvc.perform(get("/api/public/room-types/{id}/reviews", roomTypeId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/rooms/{id}", 999999L))
            .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUB06: Đăng ký nhận bản tin khuyến mãi lưu xuống CSDL và xử lý idempotent")
    void newsletterSubscriptionApiShouldValidateAndSucceed() throws Exception {
        mockMvc.perform(post("/api/public/newsletter/subscribe")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"KhachHang@utehotel.vn\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.email").value("khachhang@utehotel.vn"))
            .andExpect(jsonPath("$.data.subscribed").value(true))
            .andExpect(jsonPath("$.data.alreadySubscribed").value(false));

        assertThat(newsletterSubscriberRepository.existsByEmailIgnoreCase("khachhang@utehotel.vn")).isTrue();

        // Đăng ký trùng email vẫn thành công và báo alreadySubscribed=true
        mockMvc.perform(post("/api/public/newsletter/subscribe")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"khachhang@utehotel.vn\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.alreadySubscribed").value(true));

        mockMvc.perform(post("/api/public/newsletter/subscribe")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"invalid-email\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("REQ-009: Chuyển đổi đa ngôn ngữ VI/EN qua ?lang= và Cookie UTEHOTEL_LANG")
    void localeSwitcherShouldToggleVietnameseAndEnglishViaCookie() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Trang chủ")))
            .andExpect(content().string(Matchers.containsString("id=\"langSwitcherEn\"")));

        MvcResult enResult = mockMvc.perform(get("/").param("lang", "en"))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Where Nature, Heritage, and Refined Living Meet")))
            .andExpect(content().string(Matchers.containsString("Ha Noi 21°N - Da Nang 16°N - Saigon 10°N")))
            .andExpect(content().string(Matchers.containsString("Search Rooms")))
            .andExpect(content().string(Matchers.containsString("Three Architectural Signatures in Vietnam")))
            .andExpect(content().string(Matchers.containsString("Signature Sanctuary Experiences")))
            .andExpect(content().string(Matchers.containsString("Earth Lab: Where Sanctuary Living Meets Conservation")))
            .andExpect(content().string(Matchers.containsString("room types")))
            .andReturn();

        Cookie langCookie = enResult.getResponse().getCookie("UTEHOTEL_LANG");
        assertThat(langCookie).isNotNull();
        assertThat(langCookie.getValue()).isEqualTo("en");

        // Cookie giữ ngôn ngữ tiếng Anh ở các trang tiếp theo (/branches, /rooms, /booking/lookup)
        mockMvc.perform(get("/branches").cookie(langCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("UTEHotel Collection Destinations")));

        mockMvc.perform(get("/branches").param("experience", "coastal").cookie(langCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Filtering by experience:")))
            .andExpect(content().string(Matchers.containsString("UTEHotel Sanctuary Da Nang")));

        Long danangBranchId = roomSearchService.getActiveBranches("Đà Nẵng").get(0).getId();
        mockMvc.perform(get("/branches/{id}", danangBranchId).param("experience", "coastal").cookie(langCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Signature Experiences at This Property")))
            .andExpect(content().string(Matchers.containsString("Selected Experience")));

        mockMvc.perform(get("/rooms").cookie(langCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Search Filters")))
            .andExpect(content().string(Matchers.containsString("Apply Filters")))
            .andExpect(content().string(Matchers.containsString("available room types")))
            .andExpect(content().string(Matchers.containsString("55-inch Smart TV")))
            .andExpect(content().string(Matchers.containsString("Climate Control")));

        mockMvc.perform(get("/booking/lookup").cookie(langCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Invoice Lookup")))
            .andExpect(content().string(Matchers.containsString("Lookup Invoice")));

        // Kiểm tra Checkout ở chế độ EN: dịch vụ được dịch sang EN và bỏ phần danh mục trong ngoặc
        BranchSummaryDTO firstBranch = roomSearchService.getActiveBranches(null).get(0);
        RoomTypeSearchResultDTO firstRoom = roomSearchService.searchAvailableRoomTypes(
            RoomSearchFilterRequest.builder()
                .branchId(firstBranch.getId())
                .checkIn(LocalDate.now().plusDays(10))
                .checkOut(LocalDate.now().plusDays(11))
                .numGuests(2)
                .build()
        ).getContent().get(0);

        MvcResult checkoutEnRes = mockMvc.perform(get("/booking/checkout")
                .cookie(langCookie)
                .param("branchId", String.valueOf(firstBranch.getId()))
                .param("roomTypeId", String.valueOf(firstRoom.getId()))
                .param("checkIn", LocalDate.now().plusDays(10).toString())
                .param("checkOut", LocalDate.now().plusDays(11).toString())
                .param("quantity", "1")
                .param("numGuests", "2"))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Buffet Breakfast")))
            .andExpect(content().string(Matchers.containsString("Airport Shuttle")))
            .andExpect(content().string(Matchers.containsString("Same-Day Laundry Service")))
            .andExpect(content().string(Matchers.containsString("60-Min Herbal Full-Body Massage")))
            .andExpect(content().string(Matchers.containsString("In-Room Extra Bed Setup")))
            .andExpect(content().string(Matchers.containsString("Romantic Floral Celebration Setup")))
            .andExpect(content().string(Matchers.containsString("Late Check-Out Until 16:00")))
            .andExpect(content().string(Matchers.containsString(">set<")))
            .andExpect(content().string(Matchers.containsString(">session<")))
            .andExpect(content().string(Matchers.containsString(">night<")))
            .andExpect(content().string(Matchers.containsString(">package<")))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Coca"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Lavie"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Mineral Water"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Buffet sáng"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Xe riêng"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Giặt ủi"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Massage thảo dược"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString(">bộ<"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("(Ẩm thực"))))
            .andReturn();

        @SuppressWarnings("unchecked")
        List<com.hotel.chain.dto.response.OnlineServiceOptionDTO> onlineServices =
            (List<com.hotel.chain.dto.response.OnlineServiceOptionDTO>) checkoutEnRes.getModelAndView().getModel().get("availableServices");
        assertThat(onlineServices)
            .extracting(com.hotel.chain.dto.response.OnlineServiceOptionDTO::getServiceName)
            .filteredOn(name -> name != null && name.toLowerCase(Locale.ROOT).contains("buffet"))
            .hasSize(1);
        assertThat(onlineServices)
            .extracting(com.hotel.chain.dto.response.OnlineServiceOptionDTO::getServiceName)
            .noneMatch(name -> name != null && name.contains("&"));
        assertThat(onlineServices)
            .extracting(com.hotel.chain.dto.response.OnlineServiceOptionDTO::getServiceCode)
            .noneMatch(code -> code.startsWith("WATER") || code.startsWith("COCA")
                || code.startsWith("BF-") || code.startsWith("AIRPORT-"));

        // Kiểm tra hóa đơn tra cứu công khai ở chế độ EN
        mockMvc.perform(get("/lookup")
                .cookie(langCookie)
                .param("bookingCode", "BK-DEMO-CHECKIN")
                .param("phone", "0988776655"))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Partially Paid")))
            .andExpect(content().string(Matchers.containsString("Advance Deposit")))
            .andExpect(content().string(Matchers.containsString("Succeeded")))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Đã thanh toán một phần"))));

        // Kiểm tra PDF hóa đơn sinh ra ở chế độ EN
        MvcResult pdfEnRes = mockMvc.perform(get("/lookup/invoice")
                .cookie(langCookie)
                .param("bookingCode", "BK-DEMO-CHECKIN")
                .param("phone", "0988776655"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF))
            .andReturn();
        try (PdfReader pdfReader = new PdfReader(pdfEnRes.getResponse().getContentAsByteArray())) {
            String pdfText = new PdfTextExtractor(pdfReader).getTextFromPage(1);
            assertThat(pdfText)
                .contains("E-INVOICE")
                .contains("GUEST INFORMATION")
                .contains("PROPERTY & ITINERARY")
                .contains("ACCOMMODATION DETAILS")
                .contains("PAYMENT & INVOICE SUMMARY")
                .contains("PAYMENT HISTORY")
                .contains("Partially Paid")
                .contains("Advance Deposit")
                .contains("ONLINE INVOICE VERIFICATION");
        }

        // Chuyển lại Tiếng Việt qua ?lang=vi
        MvcResult viResult = mockMvc.perform(get("/").cookie(langCookie).param("lang", "vi"))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Trang chủ")))
            .andReturn();
        assertThat(viResult.getResponse().getCookie("UTEHOTEL_LANG")).isNotNull();
        assertThat(viResult.getResponse().getCookie("UTEHOTEL_LANG").getValue()).isEqualTo("vi");
    }

    @Test
    @DisplayName("BK04: Alias /booking/lookup hoạt động tương đương /lookup")
    void bookingLookupAliasShouldWorkAlongsideLookup() throws Exception {
        mockMvc.perform(get("/booking/lookup"))
            .andExpect(status().isOk())
            .andExpect(view().name("public/lookup"))
            .andExpect(model().attribute("lookupBasePath", "/booking/lookup"));

        mockMvc.perform(get("/lookup"))
            .andExpect(status().isOk())
            .andExpect(view().name("public/lookup"))
            .andExpect(model().attribute("lookupBasePath", "/lookup"));
    }

    @Test
    @DisplayName("Email EN + I18nTextService dịch đúng perks, notes hủy đơn và nội dung email tiếng Anh")
    void englishEmailTemplatesAndDynamicI18nTextShouldTranslateCleanly() throws Exception {
        String lookupUrl = qrInvoiceService.buildDefaultLookupUrl("BK-EN-MAIL-01", "0901234567") + "&lang=en";
        Map<String, Object> confirmedVars = new LinkedHashMap<>();
        confirmedVars.put("isEn", true);
        confirmedVars.put("bookingCode", "BK-EN-MAIL-01");
        confirmedVars.put("customerName", "John Sanctuary");
        confirmedVars.put("branchName", "UTEHotel Sanctuary Da Nang");
        confirmedVars.put("branchAddress", "88 Vo Nguyen Giap Blvd., Son Tra District, Da Nang");
        confirmedVars.put("branchPhone", "0236-3988776");
        confirmedVars.put("checkIn", "05-12-2026");
        confirmedVars.put("checkOut", "06-12-2026");
        confirmedVars.put("nights", 1);
        confirmedVars.put("roomTypes", List.of("Superior Sea View (Da Nang)"));
        confirmedVars.put("roomNumbers", List.of("101"));
        confirmedVars.put("totalAmount", "1,080,000 VND");
        confirmedVars.put("depositAmount", "540,000 VND");
        confirmedVars.put("remainingAmount", "540,000 VND");
        confirmedVars.put("lookupUrl", lookupUrl);
        confirmedVars.put("hasLookupQr", true);

        byte[] qrBytes = qrInvoiceService.generateQrPng(lookupUrl, 180);
        MimeMessage confirmedMsg = asyncEmailSender.buildMimeMessage(
            "guest@example.com",
            "Booking Confirmation BK-EN-MAIL-01 - UTEHotel",
            "email/booking-confirmed",
            confirmedVars,
            Map.of("lookupQr", qrBytes),
            Locale.ENGLISH
        );
        String confirmedBody = extractAllText(confirmedMsg);
        assertThat(confirmedBody)
            .contains("Your reservation has been confirmed")
            .contains("Confirmed Stay Itinerary Details")
            .contains("Advance Deposit Paid")
            .contains("48 hours")
            .contains("BK-EN-MAIL-01");

        Map<String, Object> cancelledVars = new LinkedHashMap<>();
        cancelledVars.put("isEn", true);
        cancelledVars.put("bookingCode", "BK-EN-MAIL-02");
        cancelledVars.put("customerName", "John Sanctuary");
        cancelledVars.put("branchName", "UTEHotel Sanctuary Da Nang");
        cancelledVars.put("branchAddress", "88 Vo Nguyen Giap Blvd., Son Tra District, Da Nang");
        cancelledVars.put("checkIn", "05-12-2026");
        cancelledVars.put("checkOut", "06-12-2026");
        cancelledVars.put("refundEligible", true);
        cancelledVars.put("refundAmount", "540,000 VND");
        cancelledVars.put("homeUrl", "http://localhost:8080/rooms?lang=en");

        MimeMessage cancelledMsg = asyncEmailSender.buildMimeMessage(
            "guest@example.com",
            "Booking Cancellation BK-EN-MAIL-02 - UTEHotel",
            "email/booking-cancelled",
            cancelledVars,
            null,
            Locale.ENGLISH
        );
        String cancelledBody = extractAllText(cancelledMsg);
        assertThat(cancelledBody)
            .contains("Your reservation has been cancelled")
            .contains("CANCELLED BOOKING DETAILS")
            .contains("Eligible for Advance Deposit Refund");

        String enPerks = i18nTextService.requestedPerks(
            "Nhận/trả phòng linh hoạt (+2 giờ); Ưu tiên nâng hạng phòng miễn phí khi check-in (nếu còn trống); Áp dụng 300000 đ Credit dịch vụ",
            true
        );
        assertThat(enPerks)
            .contains("Flexible check-in/check-out (+2h)")
            .contains("Priority complimentary room upgrade upon check-in")
            .contains("Applied 300,000 đ service credit");

        String enNote = i18nTextService.bookingNotes(
            "Hủy lúc 2026-12-04T15:09:11.536449500 (Khách chủ động hủy trực tuyến). Hủy trong vòng 48 giờ trước giờ nhận phòng, không áp dụng hoàn khoản trả trước.",
            true
        );
        assertThat(enNote)
            .contains("Cancelled at 2026-12-04 15:09:11 (Customer cancelled online).")
            .contains("Cancelled within 48 hours before check-in; prepaid deposit is non-refundable.");
    }

    private String extractAllText(Part part) throws Exception {
        Object content = part.getContent();
        if (content instanceof String str) {
            return str;
        }
        if (content instanceof Multipart mp) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < mp.getCount(); i++) {
                sb.append(extractAllText(mp.getBodyPart(i))).append('\n');
            }
            return sb.toString();
        }
        return "";
    }

    @Test
    @DisplayName("EN đồng bộ Ha Noi, tên chi nhánh, màn hình Auth (Login/Register/Forgot/Change) và Hồ sơ hội viên")
    void branchNamesHaNoiAuthAndProfileShouldLocalizeInEnglish() throws Exception {
        assertThat(i18nTextService.branchName("UTEHotel Heritage Hà Nội", true))
            .isEqualTo("UTEHotel Heritage Ha Noi");
        assertThat(i18nTextService.branchName("UTEHotel Sanctuary Đà Nẵng", true))
            .isEqualTo("UTEHotel Sanctuary Da Nang");
        assertThat(i18nTextService.branchName("UTEHotel Riverside Sài Gòn", true))
            .isEqualTo("UTEHotel Riverside Saigon");
        assertThat(i18nTextService.roomName("Executive Suite (Hà Nội)", true))
            .isEqualTo("Executive Suite (Ha Noi)");
        assertThat(i18nTextService.loyaltyTxType(com.hotel.chain.entity.enums.LoyaltyTransactionType.EARN, true))
            .isEqualTo("Stay Points Earned");
        assertThat(i18nTextService.loyaltyTxType(com.hotel.chain.entity.enums.LoyaltyTransactionType.REFUND, true))
            .isEqualTo("Points Refunded on Hold Cancellation");
        assertThat(i18nTextService.loyaltyTxDesc("Điểm tích lũy hội viên Gold Member từ các kỳ lưu trú trước", true))
            .isEqualTo("Accumulated Gold Member loyalty points from previous stays");
        assertThat(i18nTextService.loyaltyTxDesc("Đổi 315 điểm trừ trực tiếp vào đơn BK-TEST-1", true))
            .isEqualTo("Redeemed 315 points directly toward booking BK-TEST-1");

        Cookie enCookie = new Cookie("UTEHOTEL_LANG", "en");

        mockMvc.perform(get("/branches").cookie(enCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("UTEHotel Heritage Ha Noi")))
            .andExpect(content().string(Matchers.containsString("UTEHotel Sanctuary Da Nang")))
            .andExpect(content().string(Matchers.containsString("UTEHotel Riverside Saigon")))
            .andExpect(content().string(Matchers.not(Matchers.containsString("UTEHotel Heritage Hà Nội"))));

        // Dùng khoảng ngày nằm ngoài dữ liệu seed báo cáo doanh thu để không phụ thuộc
        // vào việc các phòng Deluxe còn trống hay không tại thời điểm chạy test.
        LocalDate farFuture = LocalDate.now().plusMonths(6);
        mockMvc.perform(get("/rooms")
                .param("checkIn", farFuture.toString())
                .param("checkOut", farFuture.plusDays(1).toString())
                .cookie(enCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Search Available Rooms")))
            .andExpect(content().string(Matchers.containsString("Deluxe Old Quarter View")))
            .andExpect(content().string(Matchers.containsString("UTEHotel Heritage Ha Noi")))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Tìm kiếm và lọc phòng trống"))));

        mockMvc.perform(get("/login").cookie(enCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Welcome Back")))
            .andExpect(content().string(Matchers.containsString("Username or Email")))
            .andExpect(content().string(Matchers.containsString("Guest (customer1)")))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Chào mừng trở"))));

        mockMvc.perform(get("/login").param("error", "true").cookie(enCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Incorrect username, email, or password.")));

        mockMvc.perform(get("/register").cookie(enCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Member Registration")))
            .andExpect(content().string(Matchers.containsString("Create Member Account")));

        mockMvc.perform(post("/register")
                .with(csrf())
                .cookie(enCookie)
                .param("fullName", "")
                .param("username", "testuser_en")
                .param("email", "testuser_en@example.com")
                .param("phone", "0912345678")
                .param("password", "Secret123")
                .param("confirmPassword", "Different123"))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Confirmation password does not match")))
            .andExpect(content().string(Matchers.containsString("Please enter your full name")));

        mockMvc.perform(get("/forgot-password").cookie(enCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Password Recovery")))
            .andExpect(content().string(Matchers.containsString("Send Recovery Request")));

        mockMvc.perform(get("/change-password").param("token", "demo-token").cookie(enCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Change Account Password")))
            .andExpect(content().string(Matchers.containsString("Administrator Temporary Password")));

        MvcResult loginResult = mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", "customer1")
                .param("password", "123456"))
            .andExpect(status().is3xxRedirection())
            .andReturn();
        Cookie jwtCookie = loginResult.getResponse().getCookie("ACCESS_TOKEN");
        assertThat(jwtCookie).isNotNull();

        mockMvc.perform(get("/customer/profile").cookie(jwtCookie, enCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Member Profile &amp; Loyalty")))
            .andExpect(content().string(Matchers.containsString("Membership Tier Benefits")))
            .andExpect(content().string(Matchers.containsString("Standard Discount")))
            .andExpect(content().string(Matchers.containsString("+1 hr")))
            .andExpect(content().string(Matchers.containsString("+2 hrs")))
            .andExpect(content().string(Matchers.containsString("Points Ledger")))
            .andExpect(content().string(Matchers.containsString("Points Earned &amp; Redeemed History")))
            .andExpect(content().string(Matchers.containsString("Bookings &amp; Applied Privileges")))
            .andExpect(content().string(Matchers.containsString("UTEHotel Heritage Ha Noi")))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Quyền lợi từng hạng thành viên"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("UTEHotel Heritage Hà Nội"))));
    }

    @Test
    @DisplayName("Navbar tài khoản đã đăng nhập không hiển thị cụm ROLE và liên kết OpenAPI Swagger")
    @org.springframework.security.test.context.support.WithUserDetails("customer1")
    void authenticatedNavbarShouldHideRoleBadgeAndSwaggerLink() throws Exception {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.not(Matchers.containsString("ROLE_CUSTOMER"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("/swagger-ui.html"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Tài liệu OpenAPI Swagger"))));

        mockMvc.perform(get("/").cookie(new Cookie("UTEHOTEL_LANG", "en")))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.not(Matchers.containsString("ROLE_CUSTOMER"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("/swagger-ui.html"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("OpenAPI Swagger Docs"))));
    }

    @Test
    @DisplayName("OpenAPI 3 / Swagger specification endpoint hoạt động công khai")
    void openApiDocsShouldBeAccessiblePublicly() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.info.title").value("UTEHotel Collection REST API"));
    }
}
