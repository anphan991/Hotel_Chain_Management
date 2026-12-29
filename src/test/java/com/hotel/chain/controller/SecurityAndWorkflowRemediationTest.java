package com.hotel.chain.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotel.chain.controller.api.ChatbotTestApiController;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.BookingDetail;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.PriceList;
import com.hotel.chain.entity.Room;
import com.hotel.chain.entity.RoomImage;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.CleaningStatus;
import com.hotel.chain.entity.enums.InvoiceStatus;
import com.hotel.chain.entity.enums.PaymentStatus;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.entity.enums.RoomStatus;
import com.hotel.chain.entity.enums.TransactionType;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.BookingDetailRepository;
import com.hotel.chain.repository.BookingRepository;
import com.hotel.chain.repository.CustomerRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.repository.PaymentRepository;
import com.hotel.chain.repository.PriceListRepository;
import com.hotel.chain.repository.RoomImageRepository;
import com.hotel.chain.repository.RoomRepository;
import com.hotel.chain.repository.RoomTypeRepository;
import com.hotel.chain.service.impl.PayosGatewayService;
import jakarta.servlet.http.Cookie;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityAndWorkflowRemediationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private ApplicationContext applicationContext;
    @Autowired private AccountRepository accountRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private HotelBranchRepository branchRepository;
    @Autowired private RoomTypeRepository roomTypeRepository;
    @Autowired private RoomRepository roomRepository;
    @Autowired private RoomImageRepository roomImageRepository;
    @Autowired private PriceListRepository priceListRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private BookingDetailRepository bookingDetailRepository;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private PayosGatewayService payosGatewayService;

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
    @DisplayName("PayOS: Từ chối webhook thanh toán thiếu tiền và xóa payosOrderCode cũ khi gộp đơn")
    void payosRejectsUnderpaymentWebhookAndClearsStaleOrderCodeOnMerge() throws Exception {
        HotelBranch dn = branchRepository.findByBranchCode("CN-DANANG").orElseThrow();
        var dnTypes = roomTypeRepository.findByBranchId(dn.getId());
        assertThat(dnTypes).hasSizeGreaterThanOrEqualTo(2);
        RoomType rt1 = dnTypes.get(0);
        RoomType rt2 = dnTypes.get(1);

        LocalDate checkIn = LocalDate.now().plusDays(160);
        LocalDate checkOut = checkIn.plusDays(2);
        MockHttpSession guestSession = new MockHttpSession();

        String createPayload1 = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,"
                + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                + "\"customerName\":\"Khách PayOS Bảo Mật\",\"customerEmail\":\"sec.payos@utehotel.vn\","
                + "\"customerPhone\":\"0944556677\",\"customerIdentityCard\":\"079099112233\"}",
            dn.getId(), rt1.getId(), checkIn, checkOut
        );
        MvcResult create1 = mockMvc.perform(post("/api/bookings/create")
                .session(guestSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createPayload1))
            .andExpect(status().isCreated())
            .andReturn();
        String bookingCode = objectMapper.readTree(create1.getResponse().getContentAsString())
            .path("data").path("bookingCode").asText();

        MvcResult payRes = mockMvc.perform(post("/api/payments/create-payos-url")
                .session(guestSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookingCode\":\"" + bookingCode + "\"}"))
            .andExpect(status().isOk())
            .andReturn();
        long oldOrderCode = objectMapper.readTree(payRes.getResponse().getContentAsString())
            .path("data").path("orderCode").asLong();

        // Gửi webhook chữ ký hợp lệ nhưng amount nhỏ hơn depositAmount -> phải bị từ chối 400
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orderCode", oldOrderCode);
        data.put("amount", 1000L);
        data.put("description", "Underpay test");
        String validSig = payosGatewayService.signWebhookData(data);
        Map<String, Object> underpayWebhook = new LinkedHashMap<>();
        underpayWebhook.put("code", "00");
        underpayWebhook.put("desc", "success");
        underpayWebhook.put("data", data);
        underpayWebhook.put("signature", validSig);

        mockMvc.perform(post("/api/payments/payos-webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(underpayWebhook)))
            .andExpect(status().isBadRequest());

        assertThat(bookingRepository.findByBookingCode(bookingCode).orElseThrow().getStatus())
            .isEqualTo(BookingStatus.PENDING);

        // Đặt thêm phòng gộp vào đơn -> xóa payosOrderCode cũ và đánh dấu payment PENDING cũ là FAILED
        String mergePayload = String.format(
            "{\"existingBookingCode\":\"%s\",\"activeBookingCodes\":[\"%s\"],"
                + "\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,"
                + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                + "\"customerName\":\"Khách PayOS Bảo Mật\",\"customerEmail\":\"sec.payos@utehotel.vn\","
                + "\"customerPhone\":\"0944556677\",\"customerIdentityCard\":\"079099112233\"}",
            bookingCode, bookingCode, dn.getId(), rt2.getId(), checkIn, checkOut
        );
        mockMvc.perform(post("/api/bookings/create")
                .session(guestSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(mergePayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.bookingCode").value(bookingCode));

        Booking mergedBooking = bookingRepository.findByBookingCode(bookingCode).orElseThrow();
        assertThat(mergedBooking.getPayosOrderCode()).isNull();
        assertThat(paymentRepository.findByTransactionCodeOrderByIdAsc(String.valueOf(oldOrderCode)))
            .isNotEmpty()
            .allSatisfy(p -> assertThat(p.getPaymentStatus()).isEqualTo(PaymentStatus.FAILED));
    }

    @Test
    @DisplayName("Auth: Nhập sai OTP 5 lần tự hủy mã xác thực; đổi mật khẩu làm vô hiệu JWT token cũ ngay lập tức")
    void otpFiveFailedAttemptsInvalidateTokenAndPasswordChangeRevokesJwt() throws Exception {
        String sfx = UUID.randomUUID().toString().substring(0, 6);
        String username = "sec_auth_" + sfx;
        String email = username + "@utehotel.vn";
        Account acc = accountRepository.save(Account.builder()
            .username(username)
            .passwordHash(passwordEncoder.encode("InitPass123"))
            .fullName("Người Dùng Bảo Mật")
            .email(email)
            .phone("0907778899")
            .role(Role.ROLE_CUSTOMER)
            .isActive(true)
            .build());
        customerRepository.save(Customer.builder()
            .account(acc)
            .fullName(acc.getFullName())
            .email(email)
            .phone("0907778899")
            .identityCard("0790" + sfx.toUpperCase())
            .vipRank(VipRank.STANDARD)
            .loyaltyPoints(0)
            .totalSpent(BigDecimal.ZERO)
            .build());

        mockMvc.perform(post("/forgot-password").with(csrf()).param("email", email))
            .andExpect(status().is3xxRedirection());
        String validOtp = accountRepository.findById(acc.getId()).orElseThrow()
            .getPasswordResetToken().substring(4);

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/reset-password").with(csrf())
                    .param("email", email)
                    .param("otp", "000000")
                    .param("newPassword", "NewPass123")
                    .param("confirmNewPassword", "NewPass123"))
                .andExpect(status().isOk());
        }

        Account lockedAfter5 = accountRepository.findById(acc.getId()).orElseThrow();
        assertThat(lockedAfter5.getPasswordResetToken()).isNull();
        assertThat(lockedAfter5.getPasswordResetAttempts()).isZero();

        // OTP đúng trước đó không còn hiệu lực ở lần thứ 6
        mockMvc.perform(post("/reset-password").with(csrf())
                .param("email", email)
                .param("otp", validOtp)
                .param("newPassword", "NewPass123")
                .param("confirmNewPassword", "NewPass123"))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Mã xác thực OTP hoặc email không chính xác")));

        // Kiểm tra thu hồi JWT theo tokenVersion khi đổi mật khẩu
        Cookie oldJwt = loginAs(username, "InitPass123");
        mockMvc.perform(get("/customer/profile").cookie(oldJwt))
            .andExpect(status().isOk());

        mockMvc.perform(post("/customer/change-password")
                .cookie(oldJwt)
                .with(csrf())
                .param("currentPassword", "InitPass123")
                .param("newPassword", "RotatedPass123")
                .param("confirmNewPassword", "RotatedPass123"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/customer/profile"));

        assertThat(accountRepository.findById(acc.getId()).orElseThrow().getTokenVersion()).isGreaterThan(0);

        mockMvc.perform(get("/customer/profile").cookie(oldJwt))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrlPattern("**/login*"));
    }

    @Test
    @DisplayName("Manager IDOR & Room/Image UI: Chặn Manager thao tác chi nhánh khác và cho phép bật/tắt, xóa ảnh trong chi nhánh mình")
    @WithUserDetails(value = "manager_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void managerCrossBranchIdorBlockedWhileOwnBranchManagementWorks() throws Exception {
        HotelBranch dn = branchRepository.findByBranchCode("CN-DANANG").orElseThrow();
        RoomType dnRt = findRoomType("CN-DANANG", "DN-SUP");
        Room dnRoom = roomRepository.findByBranchId(dn.getId()).stream().findFirst().orElseThrow();
        PriceList dnPrice = priceListRepository.save(PriceList.builder()
            .branch(dn)
            .roomType(dnRt)
            .priceName("DN Season Test")
            .startDate(LocalDate.now().plusDays(10))
            .endDate(LocalDate.now().plusDays(12))
            .price(new BigDecimal("2500000"))
            .isActive(true)
            .build());

        // Cross-branch IDOR bị chặn 403
        mockMvc.perform(post("/manager/rooms/save").with(csrf())
                .param("roomTypeId", dnRt.getId().toString())
                .param("roomNumber", "999")
                .param("floorNum", "9")
                .param("status", "AVAILABLE"))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/manager/rooms/{id}/status", dnRoom.getId()).with(csrf())
                .param("status", "MAINTENANCE"))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/manager/room-types/{id}/toggle", dnRt.getId()).with(csrf()))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/manager/pricing/{id}/delete", dnPrice.getId()).with(csrf()))
            .andExpect(status().isForbidden());

        // Trong chi nhánh của mình: bật/tắt RoomType và xóa RoomImage hoạt động
        RoomType hnRt = findRoomType("CN-HANOI", "HN-STD");
        boolean initialActive = Boolean.TRUE.equals(hnRt.getIsActive());
        mockMvc.perform(post("/manager/room-types/{id}/toggle", hnRt.getId()).with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/manager/rooms"));
        assertThat(roomTypeRepository.findById(hnRt.getId()).orElseThrow().getIsActive())
            .isEqualTo(!initialActive);

        RoomImage extraImg = roomImageRepository.save(RoomImage.builder()
            .roomType(hnRt)
            .imageUrl("/uploads/room-types/test-delete.png")
            .isPrimary(false)
            .displayOrder(99)
            .build());
        mockMvc.perform(post("/manager/room-types/{rtId}/images/{imgId}/delete", hnRt.getId(), extraImg.getId())
                .with(csrf()))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/manager/rooms"));
        assertThat(roomImageRepository.findById(extraImg.getId())).isEmpty();
    }

    @Test
    @DisplayName("Lễ tân trả phòng sớm có tiền cọc vượt thực tế ghi nhận giao dịch REFUND và tất toán PAID")
    @WithUserDetails(value = "reception_hn", userDetailsServiceBeanName = "customUserDetailsService")
    void earlyCheckoutWithExcessDepositRecordsRefundPaymentAndClosesInvoice() throws Exception {
        Account receptionist = accountRepository.findByUsername("reception_hn").orElseThrow();
        Room room = roomRepository.findByBranchIdAndStatus(receptionist.getBranch().getId(), RoomStatus.AVAILABLE)
            .stream().findFirst().orElseThrow();
        room.setStatus(RoomStatus.OCCUPIED);
        roomRepository.save(room);

        Customer guest = customerRepository.save(Customer.builder()
            .fullName("Khách Trả Phòng Sớm")
            .phone("0908887766")
            .email("early.checkout@utehotel.local")
            .build());

        Booking booking = bookingRepository.save(Booking.builder()
            .bookingCode("BK-EARLY-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase())
            .branch(receptionist.getBranch())
            .customer(guest)
            .bookingChannel("WEBSITE")
            .checkInDate(LocalDate.now().minusDays(1))
            .checkOutDate(LocalDate.now().plusDays(3))
            .totalAmount(new BigDecimal("6000000"))
            .depositAmount(new BigDecimal("3000000"))
            .status(BookingStatus.CHECKED_IN)
            .build());
        bookingDetailRepository.save(BookingDetail.builder()
            .booking(booking)
            .room(room)
            .pricePerNight(new BigDecimal("1500000"))
            .actualCheckIn(LocalDateTime.now().minusDays(1))
            .status("CHECKED_IN")
            .build());
        Invoice invoice = invoiceRepository.save(Invoice.builder()
            .invoiceNumber("INV-" + booking.getBookingCode())
            .booking(booking)
            .roomCharge(new BigDecimal("6000000"))
            .depositDeducted(new BigDecimal("3000000"))
            .totalAmount(new BigDecimal("6000000"))
            .remainingAmount(new BigDecimal("3000000"))
            .status(InvoiceStatus.PARTIALLY_PAID)
            .build());

        mockMvc.perform(get("/reception/check-out/{id}", booking.getId()))
            .andExpect(status().isOk())
            .andExpect(content().string(Matchers.containsString("Cần hoàn cọc cho khách")));

        mockMvc.perform(post("/reception/check-out/{id}", booking.getId())
                .with(csrf())
                .param("paymentMethod", "CASH"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/reception/invoices/" + booking.getId() + "/print?autoPrint=true"));

        Invoice settled = invoiceRepository.findById(invoice.getId()).orElseThrow();
        assertThat(settled.getStatus()).isEqualTo(InvoiceStatus.PAID);
        assertThat(settled.getRemainingAmount()).isEqualByComparingTo("0");
        assertThat(settled.getTotalAmount()).isEqualByComparingTo("1500000");

        assertThat(paymentRepository.findByInvoiceIdOrderByPaymentTimeDesc(invoice.getId()))
            .singleElement()
            .satisfies(payment -> {
                assertThat(payment.getTransactionType()).isEqualTo(TransactionType.REFUND);
                assertThat(payment.getAmount()).isEqualByComparingTo("1500000");
                assertThat(payment.getPaymentStatus()).isEqualTo(PaymentStatus.SUCCESS);
            });
        Room released = roomRepository.findById(room.getId()).orElseThrow();
        assertThat(released.getStatus()).isEqualTo(RoomStatus.AVAILABLE);
        assertThat(released.getCleaningStatus()).isEqualTo(CleaningStatus.CLEANING);
    }

    @Test
    @DisplayName("Bảo mật ChatbotTest, Review URL injection và nhân viên chưa gán chi nhánh")
    void chatbotDevOnly_reviewUnsafeUrlBlocked_andUnassignedStaffRejected() throws Exception {
        assertThat(applicationContext.getBeansOfType(ChatbotTestApiController.class)).isEmpty();
        mockMvc.perform(get("/api/chatbot/test"))
            .andExpect(status().isNotFound());

        // Staff không có branch bị chặn 403 trên màn hình lễ tân
        String staffUser = "unassigned_rec_" + UUID.randomUUID().toString().substring(0, 6);
        accountRepository.save(Account.builder()
            .username(staffUser)
            .passwordHash(passwordEncoder.encode("StaffPass123"))
            .fullName("Lễ Tân Chưa Gán Chi Nhánh")
            .email(staffUser + "@utehotel.vn")
            .phone("0901122334")
            .role(Role.ROLE_RECEPTIONIST)
            .branch(null)
            .isActive(true)
            .build());
        Cookie staffCookie = loginAs(staffUser, "StaffPass123");
        mockMvc.perform(get("/reception/bookings").cookie(staffCookie))
            .andExpect(status().isForbidden());

        // Review imageUrls chứa javascript: URL bị chặn 400
        String custUser = "rev_sec_" + UUID.randomUUID().toString().substring(0, 6);
        Account custAcc = accountRepository.save(Account.builder()
            .username(custUser)
            .passwordHash(passwordEncoder.encode("CustPass123"))
            .fullName("Khách Đánh Giá")
            .email(custUser + "@utehotel.vn")
            .phone("0903344556")
            .role(Role.ROLE_CUSTOMER)
            .isActive(true)
            .build());
        Customer cust = customerRepository.save(Customer.builder()
            .account(custAcc)
            .fullName(custAcc.getFullName())
            .email(custAcc.getEmail())
            .phone(custAcc.getPhone())
            .identityCard("0790" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
            .vipRank(VipRank.STANDARD)
            .build());
        HotelBranch hn = branchRepository.findByBranchCode("CN-HANOI").orElseThrow();
        Room hnRoom = roomRepository.findByBranchId(hn.getId()).stream().findFirst().orElseThrow();
        Booking completed = bookingRepository.save(Booking.builder()
            .bookingCode("BK-REV-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase())
            .branch(hn)
            .customer(cust)
            .bookingChannel("WEBSITE")
            .checkInDate(LocalDate.now().minusDays(3))
            .checkOutDate(LocalDate.now().minusDays(1))
            .totalAmount(new BigDecimal("2000000"))
            .depositAmount(new BigDecimal("1000000"))
            .status(BookingStatus.CHECKED_OUT)
            .build());
        bookingDetailRepository.save(BookingDetail.builder()
            .booking(completed)
            .room(hnRoom)
            .pricePerNight(new BigDecimal("1000000"))
            .status("CHECKED_OUT")
            .build());

        Cookie custCookie = loginAs(custUser, "CustPass123");
        mockMvc.perform(post("/api/customer/bookings/{id}/review", completed.getId())
                .cookie(custCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"ratingStars\":5,\"commentText\":\"Phòng rất sạch đẹp\",\"imageUrls\":\"javascript:alert(1)\"}"))
            .andExpect(status().isBadRequest());
    }
}
