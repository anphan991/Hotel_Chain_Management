package com.hotel.chain.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotel.chain.dto.response.RoomTypeSearchResultDTO;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.repository.BookingRepository;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.service.MembershipService;
import com.hotel.chain.service.RoomSearchService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OnlineBookingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RoomSearchService roomSearchService;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private MembershipService membershipService;

    @Test
    @DisplayName("BK01 / Task B2.1: Màn hình đặt phòng hiển thị lịch trình, tiền cọc 50% và tự động điền khi đăng nhập")
    void checkoutPageShouldRenderAndAutoFillLoggedInCustomer() throws Exception {
        List<RoomTypeSearchResultDTO> featured = roomSearchService.getFeaturedRoomTypes(5);
        assertThat(featured).isNotEmpty();
        RoomTypeSearchResultDTO room = featured.get(0);

        LocalDate checkIn = LocalDate.now().plusDays(10);
        LocalDate checkOut = checkIn.plusDays(2);

        // Khách vãng lai dù truyền rateType=MEMBER vẫn phải tính giá tiêu chuẩn
        mockMvc.perform(get("/booking/checkout")
                .param("branchId", room.getBranchId().toString())
                .param("roomTypeId", room.getId().toString())
                .param("checkIn", checkIn.toString())
                .param("checkOut", checkOut.toString())
                .param("quantity", "1")
                .param("numGuests", "2")
                .param("rateType", "MEMBER"))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/checkout"))
            .andExpect(model().attributeExists("roomType", "estimatedTotal", "requiredDeposit"))
            .andExpect(model().attribute("isMemberLoggedIn", false))
            .andExpect(model().attribute("useMemberRate", false))
            .andExpect(model().attribute("rateType", "STANDARD"));

        // Khách đã đăng nhập customer1 -> tự động áp dụng Member Rate (-15%) và prefill hồ sơ
        MvcResult loginResult = mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", "customer1")
                .param("password", "123456"))
            .andExpect(status().is3xxRedirection())
            .andExpect(cookie().exists("ACCESS_TOKEN"))
            .andReturn();

        Cookie jwtCookie = loginResult.getResponse().getCookie("ACCESS_TOKEN");
        assertThat(jwtCookie).isNotNull();

        mockMvc.perform(get("/booking/checkout")
                .cookie(jwtCookie)
                .param("branchId", room.getBranchId().toString())
                .param("roomTypeId", room.getId().toString())
                .param("checkIn", checkIn.toString())
                .param("checkOut", checkOut.toString()))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/checkout"))
            .andExpect(model().attribute("isMemberLoggedIn", true))
            .andExpect(model().attribute("useMemberRate", true))
            .andExpect(model().attribute("rateType", "MEMBER"))
            .andExpect(model().attributeExists("prefill"));
    }

    @Test
    @DisplayName("UC09 / Task B2.1: API /api/bookings/hold khóa phòng 15 phút, tính cọc 50% và /api/bookings/create tạo đơn PENDING")
    void holdRoomsAndCreateOnlineBookingShouldSucceedAndPreventOverbooking() throws Exception {
        List<RoomTypeSearchResultDTO> featured = roomSearchService.getFeaturedRoomTypes(5);
        assertThat(featured).isNotEmpty();
        RoomTypeSearchResultDTO room = featured.get(0);

        LocalDate checkIn = LocalDate.now().plusDays(20);
        LocalDate checkOut = checkIn.plusDays(2);

        MockHttpSession guestSession = new MockHttpSession();

        // 1. Khách vãng lai dù gửi rateType=MEMBER vẫn phải bị tính giá tiêu chuẩn
        String holdPayload = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\",\"rateType\":\"MEMBER\"}",
            room.getBranchId(), room.getId(), checkIn, checkOut
        );

        MvcResult holdResult = mockMvc.perform(post("/api/bookings/hold")
                .session(guestSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(holdPayload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.holdSessionId").isNotEmpty())
            .andExpect(jsonPath("$.data.lockedRoomIds").isArray())
            .andReturn();

        JsonNode holdJson = objectMapper.readTree(holdResult.getResponse().getContentAsString()).path("data");
        String holdSessionId = holdJson.path("holdSessionId").asText();
        BigDecimal totalAmount = holdJson.path("totalAmount").decimalValue();
        BigDecimal requiredDeposit = holdJson.path("requiredDeposit").decimalValue();
        assertThat(holdJson.path("nightlyPrice").decimalValue()).isEqualByComparingTo(room.getEffectivePrice());
        assertThat(requiredDeposit).isEqualByComparingTo(totalAmount.multiply(new BigDecimal("0.50")));

        // 2. Khách cùng phiên xem được hold; request lạ không có session/cookie bị từ chối
        mockMvc.perform(get("/api/bookings/hold/{id}", holdSessionId))
            .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/bookings/hold/{id}", holdSessionId)
                .session(guestSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.holdSessionId").value(holdSessionId));

        // 3. Yêu cầu quá số phòng còn trống -> 409 ROOM_UNAVAILABLE
        String overHoldPayload = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":99,\"numGuests\":2,\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\"}",
            room.getBranchId(), room.getId(), checkIn, checkOut
        );
        mockMvc.perform(post("/api/bookings/hold")
                .contentType(MediaType.APPLICATION_JSON)
                .content(overHoldPayload))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.errorCode").value("ROOM_UNAVAILABLE"));

        // 4. Tạo đơn đặt phòng PENDING từ holdSessionId
        String createPayload = String.format(
            "{\"holdSessionId\":\"%s\",\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,"
                + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                + "\"customerName\":\"Lê Hoàng Nam\",\"customerEmail\":\"nam.le.b21@utehotel.vn\","
                + "\"customerPhone\":\"0987654321\",\"customerIdentityCard\":\"079090005678\","
                + "\"notes\":\"Phòng tầng cao yên tĩnh\",\"rateType\":\"STANDARD\"}",
            holdSessionId, room.getBranchId(), room.getId(), checkIn, checkOut
        );

        MvcResult createResult = mockMvc.perform(post("/api/bookings/create")
                .session(guestSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.bookingCode").isNotEmpty())
            .andExpect(jsonPath("$.data.status").value("PENDING"))
            .andReturn();

        JsonNode createdData = objectMapper.readTree(createResult.getResponse().getContentAsString()).path("data");
        String bookingCode = createdData.path("bookingCode").asText();

        Booking saved = bookingRepository.findByBookingCode(bookingCode).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(BookingStatus.PENDING);
        assertThat(saved.getDepositAmount()).isEqualByComparingTo(requiredDeposit);
        assertThat(invoiceRepository.findByBookingId(saved.getId())).isPresent();

        // 5. Khách đã đăng nhập (customer1 - hạng GOLD) gọi /api/bookings/hold được tự động tính giá hạng GOLD (-10% trên ngày thường)
        MvcResult loginResult = mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", "customer1")
                .param("password", "123456"))
            .andExpect(status().is3xxRedirection())
            .andReturn();
        Cookie jwtCookie = loginResult.getResponse().getCookie("ACCESS_TOKEN");
        assertThat(jwtCookie).isNotNull();

        LocalDate memberCheckIn = LocalDate.now().plusDays(90);
        LocalDate memberCheckOut = memberCheckIn.plusDays(2);
        BigDecimal expectedGoldNightly = membershipService.calculateEffectiveNightlyRate(
            room.getBasePrice(), new BigDecimal("10.00")
        );
        String memberHoldPayload = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\"}",
            room.getBranchId(), room.getId(), memberCheckIn, memberCheckOut
        );
        MvcResult memberHoldRes = mockMvc.perform(post("/api/bookings/hold")
                .cookie(jwtCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(memberHoldPayload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.nightlyPrice").value(expectedGoldNightly.doubleValue()))
            .andReturn();

        // 6. Đặt phòng lần 1 -> Tìm thêm phòng khác -> Đặt thêm phòng lần 2 để gộp thanh toán 1 lần
        RoomTypeSearchResultDTO secondRoom = featured.stream()
            .filter(r -> r.getBranchId().equals(room.getBranchId()) && !r.getId().equals(room.getId()))
            .findFirst()
            .orElseGet(() -> featured.stream()
                .filter(r -> !r.getId().equals(room.getId()))
                .findFirst()
                .orElse(null));

        if (secondRoom != null) {
            String firstHoldId = objectMapper.readTree(memberHoldRes.getResponse().getContentAsString())
                .path("data").path("holdSessionId").asText();

            String firstBookingPayload = String.format(
                "{\"holdSessionId\":\"%s\",\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,"
                    + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                    + "\"customerName\":\"Hoàng Văn Khách\",\"customerEmail\":\"khach1@gmail.com\","
                    + "\"customerPhone\":\"0912345678\",\"customerIdentityCard\":\"001200000123\"}",
                firstHoldId, room.getBranchId(), room.getId(), memberCheckIn, memberCheckOut
            );

            MvcResult firstCreatedRes = mockMvc.perform(post("/api/bookings/create")
                    .cookie(jwtCookie)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(firstBookingPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.bookingCode").isNotEmpty())
                .andReturn();

            String firstBookingCode = objectMapper.readTree(firstCreatedRes.getResponse().getContentAsString())
                .path("data").path("bookingCode").asText();

            String secondBookingPayload = String.format(
                "{\"existingBookingCode\":\"%s\",\"activeBookingCodes\":[\"%s\"],\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,"
                    + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                    + "\"customerName\":\"Hoàng Văn Khách\",\"customerEmail\":\"khach1@gmail.com\","
                    + "\"customerPhone\":\"0912345678\",\"customerIdentityCard\":\"001200000123\"}",
                firstBookingCode, firstBookingCode, secondRoom.getBranchId(), secondRoom.getId(),
                memberCheckIn, memberCheckOut
            );

            var secondAction = mockMvc.perform(post("/api/bookings/create")
                    .cookie(jwtCookie)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(secondBookingPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.allSessionItems.length()").value(2));

            if (secondRoom.getBranchId().equals(room.getBranchId())) {
                secondAction.andExpect(jsonPath("$.data.bookingCode").value(firstBookingCode));
            }

            mockMvc.perform(get("/api/bookings/session-items")
                    .cookie(jwtCookie)
                    .param("codes", firstBookingCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.roomCount").value(2));

            // 7. Khi chưa đăng nhập hoặc đã đăng xuất, không thể xem phòng chờ thanh toán của tài khoản member
            mockMvc.perform(get("/api/bookings/session-items")
                    .param("codes", firstBookingCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.roomCount").value(0));
        }
    }

    @Test
    @DisplayName("UC09 & UC10: Chọn dịch vụ đi kèm khi checkout, khấu trừ VIP credit vào Invoice và hiển thị chuông thông báo cho hội viên")
    void checkoutWithAddOnServicesAndAuthenticatedNotificationBellShouldWork() throws Exception {
        List<RoomTypeSearchResultDTO> featured = roomSearchService.getFeaturedRoomTypes(3);
        assertThat(featured).isNotEmpty();
        RoomTypeSearchResultDTO room = featured.get(0);

        LocalDate checkIn = LocalDate.now().plusDays(120);
        LocalDate checkOut = checkIn.plusDays(2);

        // 1. Khách vãng lai không thấy chuông thông báo cá nhân trên navbar
        mockMvc.perform(get("/"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("id=\"navNotificationBtn\""))));

        // 2. Đăng nhập customer1 (GOLD -> có Credit dịch vụ chi nhánh)
        MvcResult loginResult = mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", "customer1")
                .param("password", "123456"))
            .andExpect(status().is3xxRedirection())
            .andReturn();
        Cookie jwtCookie = loginResult.getResponse().getCookie("ACCESS_TOKEN");
        assertThat(jwtCookie).isNotNull();

        mockMvc.perform(get("/").cookie(jwtCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"navNotificationBtn\"")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("id=\"navNotificationList\"")));

        mockMvc.perform(get("/js/websocket.js"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("/user/queue/notifications")));

        mockMvc.perform(get("/js/app.js"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("UteNotifications")));

        // 3. Mở checkout -> có danh sách dịch vụ đi kèm đã seed cho chi nhánh
        MvcResult checkoutResult = mockMvc.perform(get("/booking/checkout")
                .cookie(jwtCookie)
                .param("branchId", String.valueOf(room.getBranchId()))
                .param("roomTypeId", String.valueOf(room.getId()))
                .param("checkIn", checkIn.toString())
                .param("checkOut", checkOut.toString())
                .param("quantity", "1")
                .param("numGuests", "2"))
            .andExpect(status().isOk())
            .andExpect(model().attributeExists("availableServices"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Ăn sáng Buffet")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Xe đưa đón sân bay")))
            .andReturn();

        @SuppressWarnings("unchecked")
        List<com.hotel.chain.dto.response.OnlineServiceOptionDTO> availableServices =
            (List<com.hotel.chain.dto.response.OnlineServiceOptionDTO>) checkoutResult.getModelAndView().getModel().get("availableServices");
        assertThat(availableServices).hasSizeGreaterThanOrEqualTo(2);

        var firstSvc = availableServices.get(0);
        var secondSvc = availableServices.get(1);
        BigDecimal expectedServiceCharge = firstSvc.getUnitPrice().multiply(BigDecimal.valueOf(2))
            .add(secondSvc.getUnitPrice());

        // 4. Báo giá không dịch vụ vs có dịch vụ để kiểm tra netServiceCharge và VIP Credit
        String baseQuotePayload = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\",\"quantity\":1,\"numGuests\":2,\"pointsToRedeem\":0}",
            room.getBranchId(), room.getId(), checkIn, checkOut
        );
        MvcResult baseQuoteRes = mockMvc.perform(post("/api/bookings/quote")
                .cookie(jwtCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(baseQuotePayload))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode baseQuoteData = objectMapper.readTree(baseQuoteRes.getResponse().getContentAsString()).path("data");

        String servicesJson = String.format(
            "[{\"serviceId\":%d,\"quantity\":2},{\"serviceId\":%d,\"quantity\":1}]",
            firstSvc.getId(), secondSvc.getId()
        );
        String withSvcQuotePayload = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\",\"quantity\":1,\"numGuests\":2,\"pointsToRedeem\":0,\"selectedServices\":%s}",
            room.getBranchId(), room.getId(), checkIn, checkOut, servicesJson
        );
        MvcResult svcQuoteRes = mockMvc.perform(post("/api/bookings/quote")
                .cookie(jwtCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(withSvcQuotePayload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andReturn();
        JsonNode svcQuoteData = objectMapper.readTree(svcQuoteRes.getResponse().getContentAsString()).path("data");

        assertThat(svcQuoteData.path("serviceChargeTotal").decimalValue()).isEqualByComparingTo(expectedServiceCharge);
        BigDecimal serviceCreditApplied = svcQuoteData.path("serviceCreditApplied").decimalValue();
        assertThat(serviceCreditApplied).isGreaterThan(BigDecimal.ZERO);
        BigDecimal expectedNetService = svcQuoteData.path("netServiceCharge").decimalValue();
        assertThat(expectedNetService).isEqualByComparingTo(expectedServiceCharge.subtract(serviceCreditApplied));
        assertThat(svcQuoteData.path("finalTotalAmount").decimalValue())
            .isEqualByComparingTo(baseQuoteData.path("finalTotalAmount").decimalValue().add(expectedNetService));

        // 5. Hold & Create booking kèm selectedServices
        String holdPayload = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\",\"selectedServices\":%s}",
            room.getBranchId(), room.getId(), checkIn, checkOut, servicesJson
        );
        MvcResult holdRes = mockMvc.perform(post("/api/bookings/hold")
                .cookie(jwtCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(holdPayload))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode holdData = objectMapper.readTree(holdRes.getResponse().getContentAsString()).path("data");
        String holdSessionId = holdData.path("holdSessionId").asText();
        assertThat(holdData.path("totalAmount").decimalValue())
            .isEqualByComparingTo(svcQuoteData.path("finalTotalAmount").decimalValue());

        String createPayload = String.format(
            "{\"holdSessionId\":\"%s\",\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,"
                + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                + "\"customerName\":\"Hoàng Văn Khách\",\"customerEmail\":\"khach1@gmail.com\","
                + "\"customerPhone\":\"0912345678\",\"customerIdentityCard\":\"001200000123\","
                + "\"notes\":\"Đón sân bay đúng giờ\",\"selectedServices\":%s}",
            holdSessionId, room.getBranchId(), room.getId(), checkIn, checkOut, servicesJson
        );
        MvcResult createRes = mockMvc.perform(post("/api/bookings/create")
                .cookie(jwtCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.selectedServices.length()").value(2))
            .andReturn();

        JsonNode createdData = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data");
        assertThat(createdData.path("serviceChargeTotal").decimalValue()).isEqualByComparingTo(expectedServiceCharge);
        assertThat(createdData.path("serviceCreditApplied").decimalValue()).isEqualByComparingTo(serviceCreditApplied);

        Booking savedBooking = bookingRepository.findByBookingCode(createdData.path("bookingCode").asText()).orElseThrow();
        var invoice = invoiceRepository.findByBookingId(savedBooking.getId()).orElseThrow();
        assertThat(invoice.getServiceCharge()).isEqualByComparingTo(expectedServiceCharge);
        assertThat(invoice.getServiceCreditApplied()).isEqualByComparingTo(serviceCreditApplied);

        // 6. Trang chi tiết đơn hiển thị dịch vụ đã chọn và phí dịch vụ
        mockMvc.perform(get("/customer/bookings/{id}", savedBooking.getId()).cookie(jwtCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString(firstSvc.getServiceName())))
            .andExpect(content().string(org.hamcrest.Matchers.containsString(secondSvc.getServiceName())))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Dịch vụ đi kèm đã đặt")));

        // 7. Hủy đơn test để giải phóng trạng thái PENDING của customer1 khỏi session chung
        mockMvc.perform(post("/api/bookings/{code}/cancel", savedBooking.getBookingCode())
                .cookie(jwtCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Test cleanup\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }
}
