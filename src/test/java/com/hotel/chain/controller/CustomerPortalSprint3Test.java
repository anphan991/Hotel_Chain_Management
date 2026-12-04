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
import com.hotel.chain.entity.Review;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.InvoiceStatus;
import com.hotel.chain.entity.enums.PaymentMethod;
import com.hotel.chain.entity.enums.PaymentStatus;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.entity.enums.TransactionType;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.BookingDetailRepository;
import com.hotel.chain.repository.BookingRepository;
import com.hotel.chain.repository.CustomerRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.repository.PaymentRepository;
import com.hotel.chain.repository.ReviewRepository;
import com.hotel.chain.repository.RoomRepository;
import com.hotel.chain.repository.RoomTypeRepository;
import com.hotel.chain.service.QrInvoiceService;
import jakarta.servlet.http.Cookie;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.util.FileSystemUtils;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CustomerPortalSprint3Test {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private HotelBranchRepository branchRepository;

    @Autowired
    private RoomTypeRepository roomTypeRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingDetailRepository bookingDetailRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private QrInvoiceService qrInvoiceService;

    @AfterAll
    static void cleanTestUploads() throws Exception {
        FileSystemUtils.deleteRecursively(Paths.get("target/test-uploads"));
    }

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

    private Customer ensureSecondaryCustomerAccount(String username) {
        Account acc = accountRepository.findByUsername(username).orElseGet(() ->
            accountRepository.save(Account.builder()
                .username(username)
                .passwordHash(passwordEncoder.encode("123456"))
                .fullName("Trần Khách Khác")
                .email(username + "@utehotel.vn")
                .phone("0977112233")
                .role(Role.ROLE_CUSTOMER)
                .isActive(true)
                .build())
        );
        return customerRepository.findByAccountId(acc.getId()).orElseGet(() ->
            customerRepository.save(Customer.builder()
                .account(acc)
                .fullName(acc.getFullName())
                .phone(acc.getPhone())
                .email(acc.getEmail())
                .vipRank(VipRank.STANDARD)
                .totalSpent(BigDecimal.ZERO)
                .loyaltyPoints(0)
                .build())
        );
    }

    private Booking createBookingWithInvoice(
        Customer customer,
        HotelBranch branch,
        Room room,
        LocalDate checkIn,
        LocalDate checkOut,
        BookingStatus status,
        BigDecimal totalAmount,
        BigDecimal depositAmount
    ) {
        String code = "BK-S3-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        Booking booking = bookingRepository.save(Booking.builder()
            .bookingCode(code)
            .branch(branch)
            .customer(customer)
            .bookingChannel("WEBSITE")
            .checkInDate(checkIn)
            .checkOutDate(checkOut)
            .totalAmount(totalAmount)
            .depositAmount(depositAmount)
            .appliedVipRank(customer.getVipRank())
            .status(status)
            .build());

        bookingDetailRepository.save(BookingDetail.builder()
            .booking(booking)
            .room(room)
            .actualCheckIn(status == BookingStatus.CHECKED_OUT ? checkIn.atTime(14, 0) : null)
            .actualCheckOut(status == BookingStatus.CHECKED_OUT ? checkOut.atTime(11, 0) : null)
            .pricePerNight(room.getRoomType().getBasePrice())
            .numGuests(2)
            .status(status == BookingStatus.CHECKED_OUT ? "CHECKED_OUT" : "BOOKED")
            .build());

        Invoice invoice = invoiceRepository.save(Invoice.builder()
            .invoiceNumber("INV-" + code)
            .booking(booking)
            .roomCharge(totalAmount)
            .depositDeducted(depositAmount)
            .totalAmount(totalAmount)
            .remainingAmount(status == BookingStatus.CHECKED_OUT ? BigDecimal.ZERO : totalAmount.subtract(depositAmount))
            .status(status == BookingStatus.CHECKED_OUT ? InvoiceStatus.PAID : InvoiceStatus.PARTIALLY_PAID)
            .issuedAt(LocalDateTime.now())
            .build());

        paymentRepository.save(Payment.builder()
            .invoice(invoice)
            .amount(depositAmount)
            .paymentMethod(PaymentMethod.BANK_TRANSFER)
            .transactionType(TransactionType.DEPOSIT)
            .transactionCode("S3-DEP-" + code)
            .paymentStatus(PaymentStatus.SUCCESS)
            .build());

        return booking;
    }

    @Test
    @Order(1)
    @DisplayName("CUST01: Trang lịch sử đặt phòng /customer/bookings hiển thị VIP badge, tab Sprint 3 và bảo vệ quyền sở hữu")
    void cust01_bookingsPageAndApi_vipBadgeTabsAndOwnershipGuard() throws Exception {
        // 1. Chưa đăng nhập: /customer/bookings redirect tới /login; /api/customer/bookings trả 401 JSON
        mockMvc.perform(get("/customer/bookings"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("**/login"));

        mockMvc.perform(get("/api/customer/bookings"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));

        // 2. Đăng nhập customer1 (Gold Member)
        Cookie cust1Cookie = loginAs("customer1", "123456");

        mockMvc.perform(get("/customer/bookings").cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/bookings"))
            .andExpect(content().string(Matchers.containsString("Gold Member")))
            .andExpect(content().string(Matchers.containsString("Sắp tới")))
            .andExpect(content().string(Matchers.containsString("Đang lưu trú")))
            .andExpect(content().string(Matchers.containsString("Đã hoàn tất")))
            .andExpect(content().string(Matchers.containsString("Đã hủy")))
            .andExpect(content().string(Matchers.containsString("BK-202610-DONE")))
            .andExpect(content().string(Matchers.containsString("Viết đánh giá")));

        // Lọc tab CHECKED_OUT chỉ hiển thị đơn hoàn tất
        mockMvc.perform(get("/customer/bookings").param("status", "CHECKED_OUT").cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("BK-202610-DONE")))
            .andExpect(content().string(Matchers.not(Matchers.containsString("BK-202611-001"))));

        // Lọc API phân trang
        mockMvc.perform(get("/api/customer/bookings")
                .param("status", "CHECKED_OUT")
                .cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.content[0].bookingCode").value("BK-202610-DONE"))
            .andExpect(jsonPath("$.data.content[0].canWriteReview").value(true));

        // Phân trang Web /customer/bookings?page=0&size=1 và page=1&size=1
        mockMvc.perform(get("/customer/bookings")
                .param("page", "0")
                .param("size", "1")
                .cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(model().attribute("currentPage", 0))
            .andExpect(model().attribute("pageSize", 1))
            .andExpect(model().attribute("totalPages", Matchers.greaterThanOrEqualTo(2)))
            .andExpect(content().string(Matchers.containsString("id=\"customerBookingsPagination\"")));

        mockMvc.perform(get("/customer/bookings")
                .param("page", "1")
                .param("size", "1")
                .cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(model().attribute("currentPage", 1));

        // 3. /booking/my-bookings vẫn giữ tương thích tốt cho kiểm thử cũ
        mockMvc.perform(get("/booking/my-bookings").cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/my-bookings"))
            .andExpect(content().string(Matchers.containsString("Gold Member")));

        // 4. Người dùng khác truy cập trực tiếp /customer/bookings/{id} của customer1 -> bị chặn 403 Forbidden
        ensureSecondaryCustomerAccount("sprint3_cust2");
        Cookie cust2Cookie = loginAs("sprint3_cust2", "123456");
        Booking doneBooking = bookingRepository.findByBookingCode("BK-202610-DONE").orElseThrow();

        mockMvc.perform(get("/customer/bookings/{id}", doneBooking.getId()).cookie(cust2Cookie))
            .andExpect(status().isForbidden())
            .andExpect(view().name("error/403"));
    }

    @Test
    @Order(2)
    @DisplayName("CUST02: Xem chi tiết đơn và hủy phòng hoàn cọc tự động theo mốc 48 giờ")
    void cust02_bookingDetailAnd48hAutoRefundCancel() throws Exception {
        Cookie cust1Cookie = loginAs("customer1", "123456");
        Account cust1Acc = accountRepository.findByUsername("customer1").orElseThrow();
        Customer cust1 = customerRepository.findByAccountId(cust1Acc.getId()).orElseThrow();

        HotelBranch saigon = branchRepository.findByBranchCode("CN-SAIGON").orElseThrow();
        List<Room> sgRooms = roomRepository.findByBranchIdWithRoomType(saigon.getId());
        Room sgRoom = sgRooms.get(0);

        // Đơn A: check-in sau 5 ngày (>= 48 giờ) -> hoàn 100% cọc
        Booking earlyCancelBooking = createBookingWithInvoice(
            cust1, saigon, sgRoom,
            LocalDate.now().plusDays(5), LocalDate.now().plusDays(7),
            BookingStatus.CONFIRMED,
            new BigDecimal("3000000.00"), new BigDecimal("1500000.00")
        );

        mockMvc.perform(get("/customer/bookings/{id}", earlyCancelBooking.getId()).cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/booking-detail"))
            .andExpect(content().string(Matchers.containsString("Tải hóa đơn PDF")))
            .andExpect(content().string(Matchers.containsString("/customer/bookings/" + earlyCancelBooking.getId() + "/invoice")))
            .andExpect(content().string(Matchers.containsString("Đủ điều kiện hoàn 100% tiền cọc nếu hủy ngay")))
            .andExpect(content().string(Matchers.containsString("Hủy đặt phòng")));

        // Tải hóa đơn PDF trực tiếp từ chi tiết đơn của chủ sở hữu & bảo vệ 403 đối với người khác
        MvcResult pdfRes = mockMvc.perform(get("/customer/bookings/{id}/invoice", earlyCancelBooking.getId()).cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF))
            .andExpect(header().string(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                Matchers.containsString("HoaDon-" + earlyCancelBooking.getBookingCode() + ".pdf")))
            .andReturn();
        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertThat(pdfBytes).hasSizeGreaterThan(500);
        assertThat(new String(pdfBytes, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");

        ensureSecondaryCustomerAccount("sprint3_cust2");
        Cookie cust2Cookie = loginAs("sprint3_cust2", "123456");
        mockMvc.perform(get("/customer/bookings/{id}/invoice", earlyCancelBooking.getId()).cookie(cust2Cookie))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/customer/bookings/{id}/cancel", earlyCancelBooking.getId())
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Đổi lịch bay\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.status").value("CANCELLED"))
            .andExpect(jsonPath("$.data.refundEligible").value(true))
            .andExpect(jsonPath("$.data.refundAmount").value(1500000));

        // Đơn B: check-in ngày mai (< 48 giờ) -> cảnh báo mất cọc trên CUST02 và hủy không hoàn tiền
        Booking lateCancelBooking = createBookingWithInvoice(
            cust1, saigon, sgRoom,
            LocalDate.now().plusDays(1), LocalDate.now().plusDays(3),
            BookingStatus.CONFIRMED,
            new BigDecimal("2600000.00"), new BigDecimal("1300000.00")
        );

        mockMvc.perform(get("/customer/bookings/{id}", lateCancelBooking.getId()).cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("dưới 48 giờ trước nhận phòng")))
            .andExpect(content().string(Matchers.containsString("không được hoàn lại")));

        mockMvc.perform(post("/api/customer/bookings/{id}/cancel", lateCancelBooking.getId())
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Hủy sát ngày\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("CANCELLED"))
            .andExpect(jsonPath("$.data.refundEligible").value(false))
            .andExpect(jsonPath("$.data.refundAmount").value(0));
    }

    @Test
    @Order(3)
    @DisplayName("CUST03: Wishlist AJAX toggle (/api/customer/wishlist/toggle) và trang /customer/wishlist")
    void cust03_wishlistToggleAjaxAndWishlistPage() throws Exception {
        RoomType targetRoomType = roomTypeRepository.findByIsActiveTrue().stream().findFirst().orElseThrow();

        // Chưa đăng nhập gọi API toggle -> 401
        mockMvc.perform(post("/api/customer/wishlist/toggle")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"roomTypeId\":" + targetRoomType.getId() + "}"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));

        Cookie cust1Cookie = loginAs("customer1", "123456");

        // Trang chủ và trang tìm kiếm đều có nút tim data-wishlist-id
        mockMvc.perform(get("/").cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("data-wishlist-id")));

        mockMvc.perform(get("/rooms").cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("data-wishlist-id")));

        // Toggle thêm vào Wishlist
        mockMvc.perform(post("/api/customer/wishlist/toggle")
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"roomTypeId\":" + targetRoomType.getId() + "}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.inWishlist").value(true))
            .andExpect(jsonPath("$.data.totalCount").value(1))
            .andExpect(jsonPath("$.data.roomTypeId").value(targetRoomType.getId()));

        // GET API Wishlist
        mockMvc.perform(get("/api/customer/wishlist").cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data[0].roomTypeId").value(targetRoomType.getId()));

        // Trang /customer/wishlist hiển thị hạng phòng đã lưu kèm nút Đặt ngay
        mockMvc.perform(get("/customer/wishlist").cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/wishlist"))
            .andExpect(content().string(Matchers.containsString(targetRoomType.getTypeName())))
            .andExpect(content().string(Matchers.containsString("Đặt ngay")))
            .andExpect(content().string(Matchers.containsString("/booking/checkout")));

        // Toggle lần 2 -> bỏ lưu khỏi Wishlist
        mockMvc.perform(post("/api/customer/wishlist/toggle")
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"roomTypeId\":" + targetRoomType.getId() + "}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.inWishlist").value(false))
            .andExpect(jsonPath("$.data.totalCount").value(0));

        // Đồng bộ Wishlist từ localStorage Guest sau khi đăng nhập (bỏ qua ID trùng/không hợp lệ)
        mockMvc.perform(post("/api/customer/wishlist/sync")
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"roomTypeIds\":[" + targetRoomType.getId() + "," + targetRoomType.getId() + ",999999]}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data[0].roomTypeId").value(targetRoomType.getId()));

        // Dọn dẹp lại Wishlist về 0
        mockMvc.perform(post("/api/customer/wishlist/toggle")
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"roomTypeId\":" + targetRoomType.getId() + "}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.totalCount").value(0));

        // Tài khoản nhân sự (Lễ tân) vào trang công khai được gắn data-can-customer-wishlist="false" để không gọi API gây 403
        Cookie staffCookie = loginAs("reception_hn", "123456");
        mockMvc.perform(get("/").cookie(staffCookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("data-can-customer-wishlist=\"false\"")));
    }

    @Test
    @Order(4)
    @DisplayName("CUST04: Viết đánh giá sau lưu trú (chỉ CHECKED_OUT), upload tối đa 3 ảnh và lưu trạng thái PENDING")
    void cust04_writeReviewCheckedOutGuardAndImageUpload() throws Exception {
        Cookie cust1Cookie = loginAs("customer1", "123456");
        ensureSecondaryCustomerAccount("sprint3_cust2");
        Cookie cust2Cookie = loginAs("sprint3_cust2", "123456");

        Booking activeStay = bookingRepository.findByBookingCode("BK-202611-001").orElseThrow();
        Booking doneBooking = bookingRepository.findByBookingCode("BK-202610-DONE").orElseThrow();

        // 1. Đơn chưa CHECKED_OUT -> không thể gửi đánh giá
        mockMvc.perform(get("/customer/bookings/{id}/review", activeStay.getId()).cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Chưa thể viết đánh giá")));

        mockMvc.perform(post("/api/customer/bookings/{id}/review", activeStay.getId())
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"ratingStars\":5,\"commentText\":\"Phòng đẹp\"}"))
            .andExpect(status().isBadRequest());

        // 2. Khách khác gửi đánh giá cho đơn của customer1 -> 403 Forbidden
        mockMvc.perform(post("/api/customer/bookings/{id}/review", doneBooking.getId())
                .cookie(cust2Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"ratingStars\":5,\"commentText\":\"Đánh giá trái phép\"}"))
            .andExpect(status().isForbidden());

        // 3. Mở form đánh giá hợp lệ trên đơn CHECKED_OUT
        mockMvc.perform(get("/customer/bookings/{id}/review", doneBooking.getId()).cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/write-review"))
            .andExpect(content().string(Matchers.containsString("BK-202610-DONE")));

        // 4. Upload quá 3 ảnh -> từ chối và giữ nguyên trang form, không lưu review
        byte[] pngBytes = qrInvoiceService.generateQrPng("https://utehotel.vn/review-photo", 64);
        MockMultipartFile img1 = new MockMultipartFile("images", "p1.png", "image/png", pngBytes);
        MockMultipartFile img2 = new MockMultipartFile("images", "p2.png", "image/png", pngBytes);
        MockMultipartFile img3 = new MockMultipartFile("images", "p3.png", "image/png", pngBytes);
        MockMultipartFile img4 = new MockMultipartFile("images", "p4.png", "image/png", pngBytes);

        mockMvc.perform(multipart("/customer/bookings/{id}/review", doneBooking.getId())
                .file(img1).file(img2).file(img3).file(img4)
                .with(csrf())
                .cookie(cust1Cookie)
                .param("ratingStars", "5")
                .param("commentText", "Thử tải lên 4 ảnh vượt giới hạn"))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/write-review"))
            .andExpect(content().string(Matchers.containsString("tối đa 3 ảnh")));
        assertThat(reviewRepository.existsByBookingId(doneBooking.getId())).isFalse();

        // 5. Định dạng không hợp lệ (.txt) -> từ chối sạch
        MockMultipartFile badFile = new MockMultipartFile(
            "images", "malware.txt", "text/plain", "not-an-image".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/customer/bookings/{id}/review", doneBooking.getId())
                .file(badFile)
                .with(csrf())
                .cookie(cust1Cookie)
                .param("ratingStars", "4")
                .param("commentText", "File sai định dạng"))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/write-review"))
            .andExpect(content().string(Matchers.containsString("JPG, PNG hoặc WebP")));

        // 6. Gửi form hợp lệ 5 sao kèm 2 ảnh -> lưu PENDING, redirect /customer/bookings?reviewSubmitted=true
        mockMvc.perform(multipart("/customer/bookings/{id}/review", doneBooking.getId())
                .file(img1).file(img2)
                .with(csrf())
                .cookie(cust1Cookie)
                .param("ratingStars", "5")
                .param("commentText", "Phòng sạch sẽ, không gian yên tĩnh và nhân viên phục vụ tận tâm!"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/customer/bookings?reviewSubmitted=true"));

        Review savedReview = reviewRepository.findByBookingId(doneBooking.getId()).orElseThrow();
        assertThat(savedReview.getRatingStars()).isEqualTo(5);
        assertThat(savedReview.getStatus()).isEqualTo("PENDING");
        assertThat(savedReview.getImageUrls()).isNotBlank();
        String[] uploadedPaths = savedReview.getImageUrls().split(",");
        assertThat(uploadedPaths).hasSize(2);

        // Kiểm tra tệp ảnh upload cục bộ dự phòng tải lại được qua HTTP GET /uploads/**
        mockMvc.perform(get(uploadedPaths[0]))
            .andExpect(status().isOk());

        // Trang danh sách đơn hiển thị trạng thái đã đánh giá thay cho nút Viết đánh giá
        mockMvc.perform(get("/customer/bookings").param("status", "CHECKED_OUT").cookie(cust1Cookie))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Đã đánh giá")))
            .andExpect(content().string(Matchers.not(Matchers.containsString("Viết đánh giá"))));

        // Gửi lại lần 2 cho cùng đơn -> bị chặn 400
        mockMvc.perform(post("/api/customer/bookings/{id}/review", doneBooking.getId())
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"ratingStars\":4,\"commentText\":\"Đánh giá lặp\"}"))
            .andExpect(status().isBadRequest());

        // 7. Kiểm tra JSON API POST /api/customer/bookings/{id}/review trên 1 đơn CHECKED_OUT khác -> 201 Created
        Account cust1Acc = accountRepository.findByUsername("customer1").orElseThrow();
        Customer cust1 = customerRepository.findByAccountId(cust1Acc.getId()).orElseThrow();
        HotelBranch danang = branchRepository.findByBranchCode("CN-DANANG").orElseThrow();
        Room dnRoom = roomRepository.findByBranchIdWithRoomType(danang.getId()).get(0);
        Booking secondDone = createBookingWithInvoice(
            cust1, danang, dnRoom,
            LocalDate.now().minusDays(20), LocalDate.now().minusDays(18),
            BookingStatus.CHECKED_OUT,
            new BigDecimal("2400000.00"), new BigDecimal("1200000.00")
        );

        MvcResult apiRes = mockMvc.perform(post("/api/customer/bookings/{id}/review", secondDone.getId())
                .cookie(cust1Cookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"ratingStars\":4,\"commentText\":\"View biển Mỹ Khê rất thoáng đãng\",\"imageUrls\":\"https://res.cloudinary.com/demo/r1.jpg\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.status").value("PENDING"))
            .andExpect(jsonPath("$.data.ratingStars").value(4))
            .andReturn();

        JsonNode dataNode = objectMapper.readTree(apiRes.getResponse().getContentAsString()).path("data");
        assertThat(dataNode.path("imageUrls").get(0).asText()).isEqualTo("https://res.cloudinary.com/demo/r1.jpg");
    }
}
