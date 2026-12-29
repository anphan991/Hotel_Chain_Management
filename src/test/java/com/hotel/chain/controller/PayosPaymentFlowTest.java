package com.hotel.chain.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.BookingDetail;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.Payment;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.InvoiceStatus;
import com.hotel.chain.entity.enums.PaymentMethod;
import com.hotel.chain.entity.enums.PaymentStatus;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.BookingDetailRepository;
import com.hotel.chain.repository.BookingRepository;
import com.hotel.chain.repository.CustomerRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.repository.PaymentRepository;
import com.hotel.chain.repository.RoomTypeRepository;
import com.hotel.chain.service.QrInvoiceService;
import com.hotel.chain.service.impl.AsyncEmailSender;
import com.hotel.chain.service.impl.PayosGatewayService;
import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PayosPaymentFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private HotelBranchRepository branchRepository;

    @Autowired
    private RoomTypeRepository roomTypeRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingDetailRepository bookingDetailRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PayosGatewayService payosGatewayService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private QrInvoiceService qrInvoiceService;

    @Autowired
    private SpringTemplateEngine templateEngine;

    @Autowired
    private AsyncEmailSender asyncEmailSender;

    @Value("${app.mail.from:no-reply@utehotel.vn}")
    private String configuredMailFrom;

    private Cookie loginAs(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", username)
                .param("password", password))
            .andExpect(status().is3xxRedirection())
            .andReturn();
        Cookie cookie = res.getResponse().getCookie("ACCESS_TOKEN");
        assertThat(cookie).isNotNull();
        return cookie;
    }

    private RoomType findRoomType(String branchCode, String typeCode) {
        HotelBranch branch = branchRepository.findByBranchCode(branchCode).orElseThrow();
        return roomTypeRepository.findByBranchId(branch.getId()).stream()
            .filter(rt -> typeCode.equalsIgnoreCase(rt.getTypeCode()))
            .findFirst()
            .orElseThrow();
    }

    @Test
    @Order(1)
    @DisplayName("PAY01: Bước 1 không khóa phòng, chỉ khóa cứng 15 phút khi sang Bước 2 và giải phóng khi quay lại Bước 1")
    void shouldNotLockAtStep1ButLockFor15MinOnPaymentAndUnlockOnRelease() throws Exception {
        RoomType dnSup = findRoomType("CN-DANANG", "DN-SUP");

        Account p1Acc = accountRepository.save(Account.builder()
            .username("payos_vip_user")
            .passwordHash(passwordEncoder.encode("123456"))
            .fullName("Hoàng Minh Thanh Toán")
            .email("payos.vip@utehotel.vn")
            .phone("0965001122")
            .role(Role.ROLE_CUSTOMER)
            .isActive(true)
            .build());
        customerRepository.save(Customer.builder()
            .account(p1Acc)
            .fullName(p1Acc.getFullName())
            .email(p1Acc.getEmail())
            .phone(p1Acc.getPhone())
            .identityCard("079066554433")
            .vipRank(VipRank.GOLD)
            .loyaltyPoints(500)
            .totalSpent(new BigDecimal("18000000"))
            .build());
        Cookie custCookie = loginAs("payos_vip_user", "123456");

        LocalDate checkIn = LocalDate.of(2027, 5, 10);
        LocalDate checkOut = LocalDate.of(2027, 5, 12);

        // Khách 1 thêm cả 3 phòng DN-SUP vào danh sách chờ Bước 1
        String createPayload = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":3,\"numGuests\":2,"
                + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                + "\"customerName\":\"Hoàng Minh Thanh Toán\",\"customerEmail\":\"payos.vip@utehotel.vn\","
                + "\"customerPhone\":\"0965001122\",\"customerIdentityCard\":\"079066554433\"}",
            dnSup.getBranch().getId(), dnSup.getId(), checkIn, checkOut
        );
        MvcResult createRes = mockMvc.perform(post("/api/bookings/create")
                .cookie(custCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createPayload))
            .andExpect(status().isCreated())
            .andReturn();

        String bookingCode = objectMapper.readTree(createRes.getResponse().getContentAsString())
            .path("data").path("bookingCode").asText();

        Booking step1Booking = bookingRepository.findByBookingCode(bookingCode).orElseThrow();
        assertThat(step1Booking.getPaymentLocked()).isFalse();
        assertThat(step1Booking.getHoldExpiresAt()).isNull();

        // Khi đang ở Bước 1, khách khác vẫn giữ/xem được phòng bình thường (không bị khóa cứng)
        String otherHold = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\"}",
            dnSup.getBranch().getId(), dnSup.getId(), checkIn, checkOut
        );
        mockMvc.perform(post("/api/bookings/hold")
                .contentType(MediaType.APPLICATION_JSON)
                .content(otherHold))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));

        // Mở màn hình đặt phòng Bước 1 và Bước 2 -> kiểm tra câu chữ nhẹ nhàng
        mockMvc.perform(get("/booking/checkout")
                .cookie(custCookie)
                .param("branchId", dnSup.getBranch().getId().toString())
                .param("roomTypeId", dnSup.getId().toString())
                .param("checkIn", checkIn.toString())
                .param("checkOut", checkOut.toString()))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Tiếp tục xác nhận")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("02. Xác nhận dịch vụ")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Tiếp tục thanh toán tiền cọc"))))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("02. Thanh toán cọc PayOS"))));

        // Bấm xác nhận chuyển sang Bước 2 (/api/payments/create-payos-url) -> mới khóa cứng 3/3 phòng trong 15 phút
        String payReq = String.format("{\"bookingCode\":\"%s\"}", bookingCode);
        MvcResult payRes = mockMvc.perform(post("/api/payments/create-payos-url")
                .cookie(custCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(payReq))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.orderCode").isNumber())
            .andExpect(jsonPath("$.data.qrCode").isNotEmpty())
            .andExpect(jsonPath("$.data.expiresInSeconds").value(org.hamcrest.Matchers.greaterThan(800)))
            .andReturn();

        JsonNode payData = objectMapper.readTree(payRes.getResponse().getContentAsString()).path("data");
        long orderCode = payData.path("orderCode").asLong();

        Booking lockedBooking = bookingRepository.findByBookingCode(bookingCode).orElseThrow();
        assertThat(lockedBooking.getPaymentLocked()).isTrue();
        assertThat(lockedBooking.getPayosOrderCode()).isEqualTo(orderCode);
        assertThat(lockedBooking.getHoldExpiresAt()).isAfter(LocalDateTime.now().plusMinutes(13));

        // Lúc này khách khác không thể giữ phòng do đang khóa cứng 15 phút
        mockMvc.perform(post("/api/bookings/hold")
                .contentType(MediaType.APPLICATION_JSON)
                .content(otherHold))
            .andExpect(status().isConflict());

        // Quay lại Bước 1 (release-lock) -> mở khóa phòng ngay lập tức
        mockMvc.perform(post("/api/payments/release-lock")
                .cookie(custCookie)
                .param("bookingCode", bookingCode))
            .andExpect(status().isOk());

        Booking unlocked = bookingRepository.findByBookingCode(bookingCode).orElseThrow();
        assertThat(unlocked.getPaymentLocked()).isFalse();
        assertThat(unlocked.getHoldExpiresAt()).isNull();

        mockMvc.perform(post("/api/bookings/hold")
                .contentType(MediaType.APPLICATION_JSON)
                .content(otherHold))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @Order(2)
    @DisplayName("PAY02: Quá hạn 15 phút chưa thanh toán tự động nhả phòng và hoàn lại toàn bộ điểm đã đổi")
    void shouldReleaseRoomsAndRefundPointsAfter15MinutePaymentExpiry() throws Exception {
        RoomType dnSup = findRoomType("CN-DANANG", "DN-SUP");

        Account acc = accountRepository.save(Account.builder()
            .username("payos_exp_user")
            .passwordHash(passwordEncoder.encode("123456"))
            .fullName("Trần Minh Quá Hạn")
            .email("payos.exp@utehotel.vn")
            .phone("0966123456")
            .role(Role.ROLE_CUSTOMER)
            .isActive(true)
            .build());
        customerRepository.save(Customer.builder()
            .account(acc)
            .fullName(acc.getFullName())
            .email(acc.getEmail())
            .phone(acc.getPhone())
            .identityCard("079088776655")
            .vipRank(VipRank.GOLD)
            .loyaltyPoints(500)
            .totalSpent(new BigDecimal("18000000"))
            .build());

        Cookie cookie = loginAs("payos_exp_user", "123456");
        LocalDate checkIn = LocalDate.of(2027, 6, 10);
        LocalDate checkOut = LocalDate.of(2027, 6, 12);

        String createPayload = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":3,\"numGuests\":2,"
                + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                + "\"customerName\":\"Trần Minh Quá Hạn\",\"customerEmail\":\"payos.exp@utehotel.vn\","
                + "\"customerPhone\":\"0966123456\",\"customerIdentityCard\":\"079088776655\",\"pointsToRedeem\":150}",
            dnSup.getBranch().getId(), dnSup.getId(), checkIn, checkOut
        );
        MvcResult createRes = mockMvc.perform(post("/api/bookings/create")
                .cookie(cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createPayload))
            .andExpect(status().isCreated())
            .andReturn();
        String bookingCode = objectMapper.readTree(createRes.getResponse().getContentAsString())
            .path("data").path("bookingCode").asText();

        // Mở màn hình thanh toán BK02 -> khởi tạo khóa cứng 15 phút
        mockMvc.perform(get("/booking/payment")
                .cookie(cookie)
                .param("bookingCode", bookingCode))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/payment"))
            .andExpect(model().attributeExists("payment"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("02. Xác nhận dịch vụ")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Khoản thanh toán trước")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Cọc 50%"))));

        Customer afterReserve = customerRepository.findByAccountId(acc.getId()).orElseThrow();
        assertThat(afterReserve.getSafeLoyaltyPoints()).isEqualTo(350);

        // Mô phỏng hết 15 phút -> kiểm tra trạng thái kích hoạt nhả phòng + hoàn điểm
        Booking locked = bookingRepository.findByBookingCode(bookingCode).orElseThrow();
        locked.setHoldExpiresAt(LocalDateTime.now().minusSeconds(10));
        bookingRepository.save(locked);

        mockMvc.perform(get("/api/payments/status")
                .cookie(cookie)
                .param("bookingCode", bookingCode))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("EXPIRED"))
            .andExpect(jsonPath("$.data.paid").value(false));

        Booking expiredBooking = bookingRepository.findByBookingCode(bookingCode).orElseThrow();
        assertThat(expiredBooking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(expiredBooking.getPaymentLocked()).isFalse();
        assertThat(expiredBooking.getPointsReserved()).isFalse();

        Customer afterRefund = customerRepository.findByAccountId(acc.getId()).orElseThrow();
        assertThat(afterRefund.getSafeLoyaltyPoints()).isEqualTo(500);

        // Cả 3 phòng đã được mở trống trở lại
        String rebookHold = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":3,\"numGuests\":2,\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\"}",
            dnSup.getBranch().getId(), dnSup.getId(), checkIn, checkOut
        );
        mockMvc.perform(post("/api/bookings/hold")
                .contentType(MediaType.APPLICATION_JSON)
                .content(rebookHold))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @Order(3)
    @DisplayName("PAY03: Webhook PayOS xác thực chữ ký HMAC-SHA256, nâng trạng thái CONFIRMED và render BK03")
    void shouldVerifyWebhookHmacConfirmBookingSendEmailAndSwapTakenRoom() throws Exception {
        RoomType dnSup = findRoomType("CN-DANANG", "DN-SUP");
        Cookie cust1Cookie = loginAs("payos_vip_user", "123456");

        LocalDate checkIn = LocalDate.of(2027, 7, 10);
        LocalDate checkOut = LocalDate.of(2027, 7, 12);

        // Khách 1 chọn phòng 101 ở Bước 1 (chưa khóa)
        String cust1Create = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,"
                + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                + "\"customerName\":\"Hoàng Minh Thanh Toán\",\"customerEmail\":\"payos.vip@utehotel.vn\","
                + "\"customerPhone\":\"0965001122\",\"customerIdentityCard\":\"079066554433\"}",
            dnSup.getBranch().getId(), dnSup.getId(), checkIn, checkOut
        );
        MvcResult c1Res = mockMvc.perform(post("/api/bookings/create")
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(cust1Create))
            .andExpect(status().isCreated())
            .andReturn();
        String c1Code = objectMapper.readTree(c1Res.getResponse().getContentAsString())
            .path("data").path("bookingCode").asText();
        Long initialRoomIdC1 = bookingDetailRepository.findByBookingId(
            bookingRepository.findByBookingCode(c1Code).orElseThrow().getId()
        ).get(0).getRoom().getId();

        // Trong lúc Khách 1 chưa thanh toán, khách vãng lai tạo đơn và sang Bước 2 khóa luôn phòng 101 trước
        String guestCreate = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,"
                + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                + "\"customerName\":\"Nguyễn Thị Nhanh\",\"customerEmail\":\"nhanh@utehotel.vn\","
                + "\"customerPhone\":\"0933445566\",\"customerIdentityCard\":\"079091112233\"}",
            dnSup.getBranch().getId(), dnSup.getId(), checkIn, checkOut
        );
        MockHttpSession guestSession = new MockHttpSession();
        MvcResult gRes = mockMvc.perform(post("/api/bookings/create")
                .session(guestSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(guestCreate))
            .andExpect(status().isCreated())
            .andReturn();
        String guestCode = objectMapper.readTree(gRes.getResponse().getContentAsString())
            .path("data").path("bookingCode").asText();

        MvcResult guestPayRes = mockMvc.perform(post("/api/payments/create-payos-url")
                .session(guestSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookingCode\":\"" + guestCode + "\"}"))
            .andExpect(status().isOk())
            .andReturn();
        long guestOrderCode = objectMapper.readTree(guestPayRes.getResponse().getContentAsString())
            .path("data").path("orderCode").asLong();

        // Khách 1 bấm Thanh toán sau -> hệ thống tự động đổi sang phòng 102 còn trống cùng hạng DN-SUP
        mockMvc.perform(post("/api/payments/create-payos-url")
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookingCode\":\"" + c1Code + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("PENDING"));

        Booking c1AfterLock = bookingRepository.findDetailedByBookingCode(c1Code).orElseThrow();
        List<BookingDetail> c1Details = bookingDetailRepository.findByBookingId(c1AfterLock.getId());
        assertThat(c1Details.get(0).getRoom().getId()).isNotEqualTo(initialRoomIdC1);

        // Chữ ký Webhook sai -> từ chối 400
        String badWebhook = String.format(
            "{\"code\":\"00\",\"desc\":\"success\",\"data\":{\"orderCode\":%d,\"amount\":1080000},\"signature\":\"invalid_sig\"}",
            guestOrderCode
        );
        mockMvc.perform(post("/api/payments/payos-webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(badWebhook))
            .andExpect(status().isBadRequest());

        Booking guestStillPending = bookingRepository.findByBookingCode(guestCode).orElseThrow();
        assertThat(guestStillPending.getStatus()).isEqualTo(BookingStatus.PENDING);

        // Chữ ký Webhook HMAC-SHA256 hợp lệ -> xác nhận CONFIRMED, lưu Payment, gửi email và render BK03
        Map<String, Object> validData = new LinkedHashMap<>();
        validData.put("orderCode", guestOrderCode);
        validData.put("amount", guestStillPending.getDepositAmount().longValue());
        validData.put("description", "TT " + guestCode.replace("-", ""));
        validData.put("reference", "FT263310001");
        validData.put("code", "00");
        validData.put("desc", "success");
        String validSig = payosGatewayService.signWebhookData(validData);

        Map<String, Object> validBody = new LinkedHashMap<>();
        validBody.put("code", "00");
        validBody.put("desc", "success");
        validBody.put("success", true);
        validBody.put("data", validData);
        validBody.put("signature", validSig);

        mockMvc.perform(post("/api/payments/payos-webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validBody)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.code").value("00"));

        Booking guestConfirmed = bookingRepository.findByBookingCode(guestCode).orElseThrow();
        assertThat(guestConfirmed.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(guestConfirmed.getPaymentLocked()).isFalse();

        Invoice guestInv = invoiceRepository.findByBookingId(guestConfirmed.getId()).orElseThrow();
        assertThat(guestInv.getStatus()).isEqualTo(InvoiceStatus.PARTIALLY_PAID);
        assertThat(guestInv.getDepositDeducted()).isEqualByComparingTo(guestConfirmed.getDepositAmount());

        List<Payment> payments = paymentRepository.findByInvoiceIdOrderByPaymentTimeDesc(guestInv.getId());
        assertThat(payments).isNotEmpty();
        assertThat(payments.get(0).getPaymentMethod()).isEqualTo(PaymentMethod.PAYOS);
        assertThat(payments.get(0).getPaymentStatus()).isEqualTo(PaymentStatus.SUCCESS);

        // Trang BK03 /booking/success hiển thị xác nhận đặt phòng thành công + data-refund-eligible="true" (do checkIn > 48h)
        mockMvc.perform(get("/booking/success")
                .session(guestSession)
                .param("bookingCode", guestCode))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/success"))
            .andExpect(model().attribute("isConfirmed", true))
            .andExpect(model().attributeExists("primaryBooking", "bookings"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("nhanh@utehotel.vn")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("/booking/my-bookings")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("/lookup")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("data-refund-eligible=\"true\"")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("02. Xác nhận dịch vụ")));

        // Trang Đơn đã đặt: hội viên đã đăng nhập xem được danh sách đơn của mình
        mockMvc.perform(get("/booking/my-bookings")
                .cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/my-bookings"))
            .andExpect(model().attribute("isLoggedIn", true))
            .andExpect(content().string(org.hamcrest.Matchers.containsString(c1Code)));

        // Trang Đơn đã đặt: khách vãng lai tra cứu theo mã đơn và số điện thoại -> thấy đơn đã xác nhận
        mockMvc.perform(get("/booking/my-bookings")
                .param("bookingCode", guestCode)
                .param("phone", "0933445566"))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/my-bookings"))
            .andExpect(model().attributeExists("lookupResult"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString(guestCode)))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("data-refund-eligible=\"true\"")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Nguyễn Thị Nhanh")));

        // API tra cứu đơn: khớp trả 200, sai số điện thoại trả 404
        mockMvc.perform(get("/api/bookings/lookup")
                .param("bookingCode", guestCode)
                .param("phone", "0933445566"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.bookingCode").value(guestCode))
            .andExpect(jsonPath("$.data.refundEligibleIfCancelledNow").value(true))
            .andExpect(jsonPath("$.data.status").value("CONFIRMED"));

        mockMvc.perform(get("/api/bookings/lookup")
                .param("bookingCode", guestCode)
                .param("phone", "0900000000"))
            .andExpect(status().isNotFound());

        // UC14: Khách vãng lai hủy đơn CONFIRMED với SĐT sai -> từ chối 400
        mockMvc.perform(post("/api/bookings/{code}/cancel", guestCode)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"0900000000\",\"reason\":\"Thay đổi kế hoạch\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false));

        // UC14: Khách vãng lai hủy đơn CONFIRMED trước >= 48h với đúng SĐT -> hủy, đủ điều kiện hoàn tiền, tạo REFUND payment
        mockMvc.perform(post("/api/bookings/{code}/cancel", guestCode)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"0933445566\",\"reason\":\"Đổi lịch công tác\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.status").value("CANCELLED"))
            .andExpect(jsonPath("$.data.refundEligible").value(true))
            .andExpect(jsonPath("$.data.refundAmount").value(guestConfirmed.getDepositAmount().doubleValue()));

        Booking guestCancelled = bookingRepository.findByBookingCode(guestCode).orElseThrow();
        assertThat(guestCancelled.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(invoiceRepository.findByBookingId(guestCancelled.getId()).orElseThrow().getStatus())
            .isEqualTo(InvoiceStatus.CANCELLED);

        List<Payment> afterRefundPayments = paymentRepository.findByInvoiceIdOrderByPaymentTimeDesc(guestInv.getId());
        assertThat(afterRefundPayments).anyMatch(p ->
            p.getTransactionType() == com.hotel.chain.entity.enums.TransactionType.REFUND
                && p.getPaymentStatus() == PaymentStatus.PENDING
                && p.getAmount().compareTo(guestConfirmed.getDepositAmount()) == 0
        );

        // UC14: Hội viên tạo đơn sát ngày (< 48h trước 14:00 hôm nay), đổi 50 điểm, thanh toán Sandbox rồi hủy -> không hoàn tiền nhưng hoàn 50 điểm
        LocalDate urgentCheckIn = LocalDate.now();
        LocalDate urgentCheckOut = urgentCheckIn.plusDays(1);
        String urgentCreate = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,"
                + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                + "\"customerName\":\"Hoàng Minh Thanh Toán\",\"customerEmail\":\"payos.vip@utehotel.vn\","
                + "\"customerPhone\":\"0965001122\",\"customerIdentityCard\":\"079066554433\",\"pointsToRedeem\":50}",
            dnSup.getBranch().getId(), dnSup.getId(), urgentCheckIn, urgentCheckOut
        );
        MvcResult urgentRes = mockMvc.perform(post("/api/bookings/create")
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(urgentCreate))
            .andExpect(status().isCreated())
            .andReturn();
        String urgentCode = objectMapper.readTree(urgentRes.getResponse().getContentAsString())
            .path("data").path("bookingCode").asText();

        mockMvc.perform(post("/api/payments/create-payos-url")
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookingCode\":\"" + urgentCode + "\"}"))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/payments/sandbox-confirm")
                .cookie(cust1Cookie)
                .param("bookingCode", urgentCode))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.paid").value(true));

        mockMvc.perform(get("/booking/success")
                .cookie(cust1Cookie)
                .param("bookingCode", urgentCode))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("data-refund-eligible=\"false\"")));

        Long vipAccountId = accountRepository.findByUsername("payos_vip_user").orElseThrow().getId();
        int pointsBeforeCancel = customerRepository.findByAccountId(vipAccountId).orElseThrow().getSafeLoyaltyPoints();

        mockMvc.perform(post("/api/bookings/{code}/cancel", urgentCode)
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Việc đột xuất\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.status").value("CANCELLED"))
            .andExpect(jsonPath("$.data.refundEligible").value(false))
            .andExpect(jsonPath("$.data.refundAmount").value(0))
            .andExpect(jsonPath("$.data.pointsRefunded").value(50))
            .andExpect(jsonPath("$.data.message").value(org.hamcrest.Matchers.containsString("48 giờ")))
            .andExpect(jsonPath("$.data.message").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("giải phóng phòng"))));

        int pointsAfterCancel = customerRepository.findByAccountId(vipAccountId).orElseThrow().getSafeLoyaltyPoints();
        assertThat(pointsAfterCancel).isEqualTo(pointsBeforeCancel + 50);
    }

    @Test
    @Order(6)
    @DisplayName("BK04 - Tra cứu đơn công khai, sinh mã QR, tải hóa đơn PDF và dựng email xác nhận có QR CID")
    void publicLookup_qrAndPdfInvoice_andEmailTemplateRender() throws Exception {
        RoomType targetRt = findRoomType("CN-DANANG", "DN-SUP");

        LocalDate checkIn = LocalDate.of(2027, 9, 10);
        LocalDate checkOut = checkIn.plusDays(2);
        String phone = "0933445577";
        String createPayload = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,"
                + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                + "\"customerName\":\"Trần Minh Tra Cứu\",\"customerEmail\":\"lookup.guest@utehotel.vn\","
                + "\"customerPhone\":\"%s\",\"customerIdentityCard\":\"079099887711\"}",
            targetRt.getBranch().getId(), targetRt.getId(), checkIn, checkOut, phone
        );

        MockHttpSession guestSession = new MockHttpSession();
        MvcResult createRes = mockMvc.perform(post("/api/bookings/create")
                .session(guestSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createPayload))
            .andExpect(status().isCreated())
            .andReturn();
        Cookie guestAccessCookie = createRes.getResponse().getCookie("UTE_GUEST_ACCESS");
        assertThat(guestAccessCookie).isNotNull();
        String bookingCode = objectMapper.readTree(createRes.getResponse().getContentAsString())
            .path("data").path("bookingCode").asText();

        // Request từ bên ngoài không có session/cookie bị chặn
        mockMvc.perform(post("/api/payments/create-payos-url")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookingCode\":\"" + bookingCode + "\"}"))
            .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/payments/create-payos-url")
                .session(guestSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookingCode\":\"" + bookingCode + "\"}"))
            .andExpect(status().isOk());

        // Gọi sandbox-confirm không có session/cookie -> bị chặn 400
        mockMvc.perform(post("/api/payments/sandbox-confirm")
                .param("bookingCode", bookingCode))
            .andExpect(status().isBadRequest());

        // Khách thật dùng cookie UTE_GUEST_ACCESS (không cần đăng nhập) xác nhận VietQR Sandbox bình thường
        mockMvc.perform(post("/api/payments/sandbox-confirm")
                .cookie(guestAccessCookie)
                .param("bookingCode", bookingCode))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.paid").value(true));

        Booking savedBooking = bookingRepository.findByBookingCode(bookingCode).orElseThrow();
        Invoice savedInvoice = invoiceRepository.findByBookingId(savedBooking.getId()).orElseThrow();

        // 1. Truy cập trang tra cứu rỗng
        mockMvc.perform(get("/lookup"))
            .andExpect(status().isOk())
            .andExpect(view().name("public/lookup"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Tra cứu hóa đơn")));

        // 2. Tra cứu sai số điện thoại -> thông báo nhẹ nhàng, không lộ thông tin đơn
        mockMvc.perform(get("/lookup")
                .param("bookingCode", bookingCode)
                .param("phone", "0999888777"))
            .andExpect(status().isOk())
            .andExpect(view().name("public/lookup"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Chưa tìm thấy thông tin phù hợp")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Trần Minh Tra Cứu"))));

        // 3. Tra cứu đúng mã đơn + SĐT -> hiển thị chi tiết đơn, số hóa đơn, phương thức VietQR (không hiện PayOS) và nút tải PDF
        mockMvc.perform(get("/lookup")
                .param("bookingCode", bookingCode)
                .param("phone", phone))
            .andExpect(status().isOk())
            .andExpect(view().name("public/lookup"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString(bookingCode)))
            .andExpect(content().string(org.hamcrest.Matchers.containsString(savedInvoice.getInvoiceNumber())))
            .andExpect(content().string(org.hamcrest.Matchers.containsString(">VietQR<")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("PayOS"))))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("/lookup/invoice")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("/lookup/qr")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("48 giờ")));

        // 4. Endpoint QR code trả PNG hợp lệ và từ chối SĐT sai (404)
        MvcResult qrRes = mockMvc.perform(get("/lookup/qr")
                .param("bookingCode", bookingCode)
                .param("phone", phone))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.IMAGE_PNG))
            .andReturn();
        byte[] qrBytes = qrRes.getResponse().getContentAsByteArray();
        assertThat(qrBytes.length).isGreaterThan(200);
        assertThat(qrBytes[0]).isEqualTo((byte) 0x89);
        assertThat(qrBytes[1]).isEqualTo((byte) 0x50);
        assertThat(qrBytes[2]).isEqualTo((byte) 0x4E);
        assertThat(qrBytes[3]).isEqualTo((byte) 0x47);

        mockMvc.perform(get("/lookup/qr")
                .param("bookingCode", bookingCode)
                .param("phone", "0999888777"))
            .andExpect(status().isNotFound());

        // 5. Endpoint tải hóa đơn PDF trả tệp %PDF hợp lệ và đúng Content-Disposition
        MvcResult pdfRes = mockMvc.perform(get("/lookup/invoice")
                .param("bookingCode", bookingCode)
                .param("phone", phone))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF))
            .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("HoaDon-" + bookingCode + ".pdf")))
            .andReturn();
        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertThat(pdfBytes.length).isGreaterThan(1000);
        String pdfHeader = new String(pdfBytes, 0, Math.min(4, pdfBytes.length), java.nio.charset.StandardCharsets.US_ASCII);
        assertThat(pdfHeader).isEqualTo("%PDF");

        mockMvc.perform(get("/lookup/invoice")
                .param("bookingCode", bookingCode)
                .param("phone", "0999888777"))
            .andExpect(status().isNotFound());

        // 6. Mẫu email booking-confirmed dựng đúng logo UTEHOTEL, mã QR cid:lookupQr, link /lookup và mốc 48 giờ
        var branch = branchRepository.findById(targetRt.getBranch().getId()).orElseThrow();
        Context emailCtx = new Context();
        emailCtx.setVariable("bookingCode", bookingCode);
        emailCtx.setVariable("customerName", "Trần Minh Tra Cứu");
        emailCtx.setVariable("branchName", branch.getBranchName());
        emailCtx.setVariable("branchAddress", branch.getAddress() + ", " + branch.getCity());
        emailCtx.setVariable("branchPhone", branch.getPhone());
        emailCtx.setVariable("checkIn", "13-12-2026");
        emailCtx.setVariable("checkOut", "15-12-2026");
        emailCtx.setVariable("nights", 2);
        emailCtx.setVariable("roomTypes", List.of(targetRt.getTypeName()));
        emailCtx.setVariable("roomNumbers", List.of("101"));
        emailCtx.setVariable("totalAmount", "2,000,000 ₫");
        emailCtx.setVariable("depositAmount", "1,000,000 ₫");
        emailCtx.setVariable("remainingAmount", "1,000,000 ₫");
        emailCtx.setVariable("lookupUrl", qrInvoiceService.buildDefaultLookupUrl(bookingCode, phone));
        emailCtx.setVariable("hasLookupQr", true);

        String renderedEmail = templateEngine.process("email/booking-confirmed", emailCtx);
        assertThat(renderedEmail).contains("UTEHOTEL");
        assertThat(renderedEmail).contains(bookingCode);
        assertThat(renderedEmail).contains("cid:lookupQr");
        assertThat(renderedEmail).contains("/lookup?bookingCode=" + bookingCode);
        assertThat(renderedEmail).contains("48 giờ");
    }

    @Test
    @Order(7)
    @DisplayName("UC09 - Khách chưa đăng nhập dùng trùng SĐT hội viên vẫn đặt thành công, dùng CCCD hội viên bị chặn sớm ở Bước 1 và màn hình BK02 phân biệt lỗi đăng nhập")
    void guestCheckout_phoneOverlapWorks_memberIdentityBlockedAtStep1_andPaymentScreenShowsLoginPrompt() throws Exception {
        RoomType dnSup = findRoomType("CN-DANANG", "DN-SUP");
        LocalDate checkIn = LocalDate.of(2027, 10, 5);
        LocalDate checkOut = checkIn.plusDays(1);

        // 1. Khách chưa đăng nhập dùng SĐT trùng với customer1 (0912345678) nhưng CCCD riêng -> đặt và sang Bước 2 bình thường
        String guestSamePhonePayload = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,"
                + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                + "\"customerName\":\"Khách Vãng Lai Trùng SĐT\",\"customerEmail\":\"guest.samephone@utehotel.vn\","
                + "\"customerPhone\":\"0912345678\",\"customerIdentityCard\":\"079055667788\"}",
            dnSup.getBranch().getId(), dnSup.getId(), checkIn, checkOut
        );
        MockHttpSession guestSession = new MockHttpSession();
        MvcResult guestOkRes = mockMvc.perform(post("/api/bookings/create")
                .session(guestSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(guestSamePhonePayload))
            .andExpect(status().isCreated())
            .andReturn();
        String guestOkCode = objectMapper.readTree(guestOkRes.getResponse().getContentAsString())
            .path("data").path("bookingCode").asText();

        assertThat(payosGatewayService.isLiveConfigured()).isFalse();

        // Request ngoài không có session/cookie bị chặn trên màn hình payment và API sandbox-confirm
        mockMvc.perform(get("/booking/payment")
                .param("bookingCode", guestOkCode))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/payment"))
            .andExpect(model().attributeExists("paymentError"));
        mockMvc.perform(post("/api/payments/sandbox-confirm")
                .param("bookingCode", guestOkCode))
            .andExpect(status().isBadRequest());

        mockMvc.perform(get("/booking/payment")
                .session(guestSession)
                .param("bookingCode", guestOkCode))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/payment"))
            .andExpect(model().attributeDoesNotExist("paymentError"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("vietqrServerImg")));

        // Kiểm tra endpoint dự phòng ảnh QR ZXing cho VietQR trả về PNG hợp lệ
        MvcResult qrImgRes = mockMvc.perform(get("/api/payments/vietqr-image")
                .session(guestSession)
                .param("bookingCode", guestOkCode))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.IMAGE_PNG))
            .andReturn();
        byte[] qrImgBytes = qrImgRes.getResponse().getContentAsByteArray();
        assertThat(qrImgBytes.length).isGreaterThan(200);
        assertThat(qrImgBytes[0]).isEqualTo((byte) 0x89);
        assertThat(qrImgBytes[1]).isEqualTo((byte) 0x50);
        assertThat(qrImgBytes[2]).isEqualTo((byte) 0x4E);
        assertThat(qrImgBytes[3]).isEqualTo((byte) 0x47);

        mockMvc.perform(post("/api/payments/sandbox-confirm")
                .session(guestSession)
                .param("bookingCode", guestOkCode))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.paid").value(true));

        mockMvc.perform(get("/booking/my-bookings")
                .param("bookingCode", guestOkCode)
                .param("phone", "0912345678"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Tra cứu hóa đơn")));

        // 2. Khách chưa đăng nhập dùng đúng CCCD đang gắn tài khoản thành viên customer1 (001200000123) -> báo 409 ngay ở Bước 1, không tạo đơn mồ côi
        String guestMemberCccdPayload = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,"
                + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                + "\"customerName\":\"Người Thử Không Đăng Nhập\",\"customerEmail\":\"stranger@utehotel.vn\","
                + "\"customerPhone\":\"0912345678\",\"customerIdentityCard\":\"001200000123\"}",
            dnSup.getBranch().getId(), dnSup.getId(), checkIn.plusDays(3), checkIn.plusDays(4)
        );
        mockMvc.perform(post("/api/bookings/create")
                .contentType(MediaType.APPLICATION_JSON)
                .content(guestMemberCccdPayload))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.errorCode").value("DUPLICATE_RESOURCE"))
            .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("đăng nhập")));

        // Kiểm tra hồ sơ customer1 không bị ghi đè tên/email bởi request chưa đăng nhập
        Customer seededCust1 = accountRepository.findByUsername("customer1")
            .flatMap(acc -> customerRepository.findByAccountId(acc.getId()))
            .orElseThrow();
        assertThat(seededCust1.getEmail()).isNotEqualTo("stranger@utehotel.vn");

        // 3. Nếu người dùng chưa đăng nhập mở link /booking/payment của đơn thuộc hội viên -> hiển thị thông báo yêu cầu đăng nhập + nút /login (không hiện sai tiêu đề hết phòng)
        Cookie vipCookie = loginAs("payos_vip_user", "123456");
        Customer vipCustomer = accountRepository.findByUsername("payos_vip_user")
            .flatMap(acc -> customerRepository.findByAccountId(acc.getId()))
            .orElseThrow();
        String memberCreatePayload = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,"
                + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                + "\"customerName\":\"%s\",\"customerEmail\":\"%s\","
                + "\"customerPhone\":\"%s\",\"customerIdentityCard\":\"%s\"}",
            dnSup.getBranch().getId(), dnSup.getId(),
            checkIn.plusDays(6), checkIn.plusDays(7),
            vipCustomer.getFullName(), vipCustomer.getEmail(),
            vipCustomer.getPhone(), vipCustomer.getIdentityCard()
        );
        MvcResult memberCreateRes = mockMvc.perform(post("/api/bookings/create")
                .cookie(vipCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(memberCreatePayload))
            .andExpect(status().isCreated())
            .andReturn();
        String memberCode = objectMapper.readTree(memberCreateRes.getResponse().getContentAsString())
            .path("data").path("bookingCode").asText();

        mockMvc.perform(get("/booking/payment")
                .param("bookingCode", memberCode))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/payment"))
            .andExpect(model().attribute("paymentRequiresAuth", true))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Đơn đặt phòng này thuộc tài khoản hội viên")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("href=\"/login\"")))
            .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Phòng vừa có thay đổi về tình trạng trống"))));
    }

    @Test
    @Order(8)
    @DisplayName("UC31 - Email gửi đi dựng chuẩn multipart/alternative (plain-text + HTML), có Reply-To và đồng bộ supportEmail")
    void emailDeliverability_multipartAlternativeReplyToAndMatchingSupportEmail() throws Exception {
        String lookupUrl = qrInvoiceService.buildDefaultLookupUrl("BK-TEST-MIME-01", "0901234567");

        Map<String, Object> confirmedVars = new LinkedHashMap<>();
        confirmedVars.put("bookingCode", "BK-TEST-MIME-01");
        confirmedVars.put("customerName", "Nguyễn Văn Kiểm Tra");
        confirmedVars.put("branchName", "UTEHotel Đà Nẵng");
        confirmedVars.put("branchAddress", "01 Võ Nguyên Giáp, Đà Nẵng");
        confirmedVars.put("branchPhone", "0236-3888999");
        confirmedVars.put("checkIn", "13-12-2026");
        confirmedVars.put("checkOut", "15-12-2026");
        confirmedVars.put("nights", 2);
        confirmedVars.put("roomTypes", List.of("Deluxe Ocean View"));
        confirmedVars.put("roomNumbers", List.of("502"));
        confirmedVars.put("totalAmount", "4.000.000 ₫");
        confirmedVars.put("depositAmount", "2.000.000 ₫");
        confirmedVars.put("remainingAmount", "2.000.000 ₫");
        confirmedVars.put("lookupUrl", lookupUrl);
        confirmedVars.put("hasLookupQr", true);

        byte[] qrBytes = qrInvoiceService.generateQrPng(lookupUrl, 180);
        assertDeliverableMimeMessage(
            "Xác nhận đặt phòng BK-TEST-MIME-01 - UTEHotel",
            "email/booking-confirmed",
            confirmedVars,
            Map.of("lookupQr", qrBytes),
            List.of("BK-TEST-MIME-01", "48 giờ", lookupUrl, configuredMailFrom),
            List.of("BK-TEST-MIME-01", "cid:lookupQr", "48 giờ", configuredMailFrom),
            "lookupQr"
        );

        Map<String, Object> cancelledVars = new LinkedHashMap<>();
        cancelledVars.put("bookingCode", "BK-TEST-MIME-02");
        cancelledVars.put("customerName", "Nguyễn Văn Kiểm Tra");
        cancelledVars.put("branchName", "UTEHotel Đà Nẵng");
        cancelledVars.put("branchAddress", "01 Võ Nguyên Giáp, Đà Nẵng");
        cancelledVars.put("branchPhone", "0236-3888999");
        cancelledVars.put("checkIn", "20-12-2026");
        cancelledVars.put("checkOut", "22-12-2026");
        cancelledVars.put("nights", 2);
        cancelledVars.put("refundEligible", true);
        cancelledVars.put("refundAmount", "2.000.000 ₫");
        cancelledVars.put("homeUrl", "http://localhost:8080/rooms");

        assertDeliverableMimeMessage(
            "Hủy đặt phòng BK-TEST-MIME-02 - UTEHotel",
            "email/booking-cancelled",
            cancelledVars,
            null,
            List.of("BK-TEST-MIME-02", configuredMailFrom),
            List.of("BK-TEST-MIME-02", configuredMailFrom),
            null
        );

        assertDeliverableMimeMessage(
            "Xác nhận tài khoản UTEHotel của bạn",
            "email/account-confirmation",
            Map.of(
                "fullName", "Trần Bảo Minh",
                "confirmationUrl", "http://localhost:8080/confirm-account?token=verify-123"
            ),
            null,
            List.of("http://localhost:8080/confirm-account?token=verify-123", configuredMailFrom),
            List.of("Trần Bảo Minh", configuredMailFrom),
            null
        );

        assertDeliverableMimeMessage(
            "Mã xác thực khôi phục mật khẩu UTEHotel",
            "email/password-reset",
            Map.of(
                "fullName", "Trần Bảo Minh",
                "otp", "654321",
                "expiryMinutes", 15L
            ),
            null,
            List.of("654321", configuredMailFrom),
            List.of("654321", configuredMailFrom),
            null
        );
    }

    private void assertDeliverableMimeMessage(
        String subject,
        String templateName,
        Map<String, Object> variables,
        Map<String, byte[]> inlinePngImages,
        List<String> expectedPlainSnippets,
        List<String> expectedHtmlSnippets,
        String expectedInlineCid
    ) throws Exception {
        MimeMessage message = asyncEmailSender.buildMimeMessage(
            "guest.test@example.com", subject, templateName, variables, inlinePngImages
        );
        message.saveChanges();

        assertThat(message.getFrom()).isNotEmpty();
        assertThat(((InternetAddress) message.getFrom()[0]).getAddress()).isEqualTo(configuredMailFrom);
        assertThat(message.getReplyTo()).isNotEmpty();
        assertThat(((InternetAddress) message.getReplyTo()[0]).getAddress()).isEqualTo(configuredMailFrom);

        StringBuilder plainBuilder = new StringBuilder();
        StringBuilder htmlBuilder = new StringBuilder();
        List<String> inlineCids = new java.util.ArrayList<>();
        collectMimeParts(message.getContent(), null, plainBuilder, htmlBuilder, inlineCids);

        String plainText = plainBuilder.toString();
        String htmlBody = htmlBuilder.toString();

        assertThat(plainText).isNotBlank();
        assertThat(htmlBody).isNotBlank();
        assertThat(plainText).doesNotContain("<html").doesNotContain("<table");
        assertThat(plainText.toLowerCase(java.util.Locale.ROOT))
            .doesNotContain("vui lòng không trả lời")
            .doesNotContain("concierge@utehotel.vn");
        assertThat(htmlBody.toLowerCase(java.util.Locale.ROOT))
            .doesNotContain("vui lòng không trả lời")
            .doesNotContain("concierge@utehotel.vn");

        for (String expected : expectedPlainSnippets) {
            assertThat(plainText).contains(expected);
        }
        for (String expected : expectedHtmlSnippets) {
            assertThat(htmlBody).contains(expected);
        }
        if (expectedInlineCid != null) {
            assertThat(inlineCids).anySatisfy(cid -> assertThat(cid).contains(expectedInlineCid));
        }
    }

    private void collectMimeParts(
        Object content,
        String mimeTypeHint,
        StringBuilder plainOut,
        StringBuilder htmlOut,
        List<String> inlineCids
    ) throws Exception {
        if (content instanceof Multipart multipart) {
            for (int i = 0; i < multipart.getCount(); i++) {
                BodyPart part = multipart.getBodyPart(i);
                String[] cids = part.getHeader("Content-ID");
                if (cids != null) {
                    for (String cid : cids) {
                        inlineCids.add(cid);
                    }
                }
                if (part.isMimeType("multipart/*")) {
                    collectMimeParts(part.getContent(), part.getContentType(), plainOut, htmlOut, inlineCids);
                } else if (part.isMimeType("text/plain")) {
                    plainOut.append(part.getContent().toString());
                } else if (part.isMimeType("text/html")) {
                    htmlOut.append(part.getContent().toString());
                }
            }
        } else if (content instanceof String text) {
            if (mimeTypeHint != null && mimeTypeHint.toLowerCase(java.util.Locale.ROOT).contains("text/html")) {
                htmlOut.append(text);
            } else {
                plainOut.append(text);
            }
        }
    }
}
