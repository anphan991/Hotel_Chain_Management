package com.hotel.chain.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotel.chain.dto.response.MembershipTierPolicyDTO;
import com.hotel.chain.dto.response.ReceptionBookingDTO;
import com.hotel.chain.entity.Account;
import com.hotel.chain.entity.Booking;
import com.hotel.chain.entity.BookingDetail;
import com.hotel.chain.entity.Customer;
import com.hotel.chain.entity.HotelBranch;
import com.hotel.chain.entity.Invoice;
import com.hotel.chain.entity.LoyaltyTransaction;
import com.hotel.chain.entity.PriceList;
import com.hotel.chain.entity.RoomType;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.InvoiceStatus;
import com.hotel.chain.entity.enums.LoyaltyTransactionType;
import com.hotel.chain.entity.enums.Role;
import com.hotel.chain.entity.enums.VipRank;
import com.hotel.chain.repository.AccountRepository;
import com.hotel.chain.repository.BookingDetailRepository;
import com.hotel.chain.repository.BookingRepository;
import com.hotel.chain.repository.CustomerRepository;
import com.hotel.chain.repository.HotelBranchRepository;
import com.hotel.chain.repository.InvoiceRepository;
import com.hotel.chain.repository.LoyaltyTransactionRepository;
import com.hotel.chain.repository.PriceListRepository;
import com.hotel.chain.repository.RoomTypeRepository;
import com.hotel.chain.service.FrontOfficeService;
import com.hotel.chain.service.MembershipService;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class TieredMembershipPolicyTest {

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
    private LoyaltyTransactionRepository transactionRepository;

    @Autowired
    private PriceListRepository priceListRepository;

    @Autowired
    private MembershipService membershipService;

    @Autowired
    private FrontOfficeService frontOfficeService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Cookie loginAs(String username, String password) throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/login")
                .with(csrf())
                .param("username", username)
                .param("password", password))
            .andExpect(status().is3xxRedirection())
            .andReturn();
        Cookie jwtCookie = loginResult.getResponse().getCookie("ACCESS_TOKEN");
        assertThat(jwtCookie).isNotNull();
        return jwtCookie;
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
    @DisplayName("VIP01: Phân tầng giảm giá STANDARD/GOLD, kế thừa chi nhánh và chặn giảm % mùa cao điểm tặng điểm + credit")
    void shouldApplyTieredDiscountsBranchOverrideAndSeasonalProtection() throws Exception {
        RoomType dnSup = findRoomType("CN-DANANG", "DN-SUP");
        RoomType hnStd = findRoomType("CN-HANOI", "HN-STD");

        LocalDate normalIn = LocalDate.now().plusDays(30);
        LocalDate normalOut = normalIn.plusDays(2);

        // 1. Khách vãng lai -> giá tiêu chuẩn, 0% giảm giá
        String guestQuotePayload = String.format(
            "{\"roomTypeId\":%d,\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\",\"quantity\":1,\"numGuests\":2}",
            dnSup.getId(), normalIn, normalOut
        );
        mockMvc.perform(post("/api/bookings/quote")
                .contentType(MediaType.APPLICATION_JSON)
                .content(guestQuotePayload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.authenticatedMember").value(false))
            .andExpect(jsonPath("$.data.tierDiscountPercent").value(0))
            .andExpect(jsonPath("$.data.subtotalAfterTier").value(2400000));

        // 2. Tạo nhanh tài khoản STANDARD để xác nhận hạng STANDARD giảm 0% và tích điểm x1.0
        Account stdAcc = accountRepository.save(Account.builder()
            .username("std_tier_user")
            .passwordHash(passwordEncoder.encode("123456"))
            .fullName("Nguyễn Thành Viên Chuẩn")
            .email("std.tier@utehotel.vn")
            .phone("0988777666")
            .role(Role.ROLE_CUSTOMER)
            .isActive(true)
            .build());
        customerRepository.save(Customer.builder()
            .account(stdAcc)
            .fullName(stdAcc.getFullName())
            .email(stdAcc.getEmail())
            .phone(stdAcc.getPhone())
            .vipRank(VipRank.STANDARD)
            .loyaltyPoints(0)
            .totalSpent(BigDecimal.ZERO)
            .build());

        Cookie stdCookie = loginAs("std_tier_user", "123456");
        mockMvc.perform(post("/api/bookings/quote")
                .cookie(stdCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(guestQuotePayload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.authenticatedMember").value(true))
            .andExpect(jsonPath("$.data.appliedVipRank").value("STANDARD"))
            .andExpect(jsonPath("$.data.tierDiscountPercent").value(0))
            .andExpect(jsonPath("$.data.serviceCreditGranted").value(0))
            .andExpect(jsonPath("$.data.subtotalAfterTier").value(2400000));

        // 3. customer1 (GOLD) tại Đà Nẵng ngày thường -> giảm 10% + override 300k credit
        Cookie goldCookie = loginAs("customer1", "123456");
        mockMvc.perform(post("/api/bookings/quote")
                .cookie(goldCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(guestQuotePayload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.appliedVipRank").value("GOLD"))
            .andExpect(jsonPath("$.data.branchOverrideApplied").value(true))
            .andExpect(jsonPath("$.data.seasonalDiscountBlocked").value(false))
            .andExpect(jsonPath("$.data.tierDiscountPercent").value(10))
            .andExpect(jsonPath("$.data.tierDiscountAmount").value(240000))
            .andExpect(jsonPath("$.data.effectiveNightlyPrice").value(1080000))
            .andExpect(jsonPath("$.data.subtotalAfterTier").value(2160000))
            .andExpect(jsonPath("$.data.serviceCreditGranted").value(300000))
            .andExpect(jsonPath("$.data.flexibleHoursGranted").value(2))
            .andExpect(jsonPath("$.data.upgradeEligible").value(true));

        // 4. customer1 (GOLD) tại Hà Nội (không override GOLD) -> kế thừa mặc định chuỗi 200k credit
        String hnQuotePayload = String.format(
            "{\"roomTypeId\":%d,\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\",\"quantity\":1,\"numGuests\":2}",
            hnStd.getId(), normalIn, normalOut
        );
        mockMvc.perform(post("/api/bookings/quote")
                .cookie(goldCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(hnQuotePayload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.branchOverrideApplied").value(false))
            .andExpect(jsonPath("$.data.tierDiscountPercent").value(10))
            .andExpect(jsonPath("$.data.serviceCreditGranted").value(200000));

        // 5. Giai đoạn mùa vụ Festive Season tương lai -> chặn giảm %, giữ nguyên giá 1.450.000 đ/đêm,
        //    tặng thêm +350 điểm thưởng và 200.000 đ credit mùa vụ (tổng credit 500.000 đ)
        LocalDate seasonalIn = LocalDate.now().plusYears(2);
        LocalDate seasonalOut = seasonalIn.plusDays(2);
        PriceList seasonalPrice = priceListRepository.save(PriceList.builder()
            .branch(dnSup.getBranch())
            .roomType(dnSup)
            .priceName("Festive Season Policy Test")
            .startDate(seasonalIn)
            .endDate(seasonalOut)
            .price(new BigDecimal("1450000.00"))
            .isActive(true)
            .build());

        try {
            String seasonalPayload = String.format(
                "{\"roomTypeId\":%d,\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\",\"quantity\":1,\"numGuests\":2}",
                dnSup.getId(), seasonalIn, seasonalOut
            );
            mockMvc.perform(post("/api/bookings/quote")
                    .cookie(goldCookie)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(seasonalPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hasSeasonalPrice").value(true))
                .andExpect(jsonPath("$.data.seasonalDiscountBlocked").value(true))
                .andExpect(jsonPath("$.data.tierDiscountPercent").value(0))
                .andExpect(jsonPath("$.data.tierDiscountAmount").value(0))
                .andExpect(jsonPath("$.data.grossNightlyPrice").value(1450000))
                .andExpect(jsonPath("$.data.effectiveNightlyPrice").value(1450000))
                .andExpect(jsonPath("$.data.finalTotalAmount").value(2900000))
                .andExpect(jsonPath("$.data.seasonalBonusPoints").value(350))
                .andExpect(jsonPath("$.data.baseServiceCredit").value(300000))
                .andExpect(jsonPath("$.data.seasonalBonusCredit").value(200000))
                .andExpect(jsonPath("$.data.serviceCreditGranted").value(500000));
        } finally {
            priceListRepository.deleteById(seasonalPrice.getId());
        }
    }

    @Test
    @Order(2)
    @DisplayName("VIP02: Đổi điểm trừ trực tiếp tiền phòng khi đặt cọc và hoàn điểm khi xóa phòng chờ thanh toán")
    void shouldRedeemPointsOnCreateAndRefundOnPendingRemoval() throws Exception {
        RoomType dnSup = findRoomType("CN-DANANG", "DN-SUP");
        Cookie goldCookie = loginAs("customer1", "123456");

        Account custAcc = accountRepository.findByUsername("customer1").orElseThrow();
        Customer beforeCust = customerRepository.findByAccountId(custAcc.getId()).orElseThrow();
        int initialPoints = beforeCust.getSafeLoyaltyPoints();
        assertThat(initialPoints).isEqualTo(650);

        LocalDate checkIn = LocalDate.now().plusDays(35);
        LocalDate checkOut = checkIn.plusDays(2);

        String holdPayload = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\",\"pointsToRedeem\":200}",
            dnSup.getBranch().getId(), dnSup.getId(), checkIn, checkOut
        );
        MvcResult holdRes = mockMvc.perform(post("/api/bookings/hold")
                .cookie(goldCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(holdPayload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.pricingQuote.pointsUsed").value(200))
            .andExpect(jsonPath("$.data.pricingQuote.pointsDiscountAmount").value(200000))
            .andExpect(jsonPath("$.data.totalAmount").value(1960000))
            .andExpect(jsonPath("$.data.requiredDeposit").value(980000))
            .andReturn();

        String holdId = objectMapper.readTree(holdRes.getResponse().getContentAsString())
            .path("data").path("holdSessionId").asText();

        String createPayload = String.format(
            "{\"holdSessionId\":\"%s\",\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,"
                + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                + "\"customerName\":\"Hoàng Văn Khách\",\"customerEmail\":\"khach1@gmail.com\","
                + "\"customerPhone\":\"0912345678\",\"customerIdentityCard\":\"001200000123\","
                + "\"pointsToRedeem\":200,\"requestFlexibleHours\":true,\"requestFreeUpgrade\":true}",
            holdId, dnSup.getBranch().getId(), dnSup.getId(), checkIn, checkOut
        );

        MvcResult createRes = mockMvc.perform(post("/api/bookings/create")
                .cookie(goldCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createPayload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.data.pointsUsed").value(200))
            .andExpect(jsonPath("$.data.totalAmount").value(1960000))
            .andExpect(jsonPath("$.data.depositAmount").value(980000))
            .andExpect(jsonPath("$.data.serviceCreditGranted").value(300000))
            .andReturn();

        JsonNode createData = objectMapper.readTree(createRes.getResponse().getContentAsString()).path("data");
        String bookingCode = createData.path("bookingCode").asText();

        Booking saved = bookingRepository.findByBookingCode(bookingCode).orElseThrow();
        assertThat(saved.getAppliedVipRank()).isEqualTo(VipRank.GOLD);
        assertThat(saved.getTierDiscountAmount()).isEqualByComparingTo("240000");
        assertThat(saved.getPointsUsed()).isEqualTo(200);
        assertThat(saved.getPointsDiscountAmount()).isEqualByComparingTo("200000");
        assertThat(saved.getPointsReserved()).isTrue();
        assertThat(saved.getRequestedPerks())
            .containsIgnoringCase("linh hoạt")
            .containsIgnoringCase("nâng hạng");

        Customer afterRedeem = customerRepository.findByAccountId(custAcc.getId()).orElseThrow();
        assertThat(afterRedeem.getSafeLoyaltyPoints()).isEqualTo(450);

        List<BookingDetail> details = bookingDetailRepository.findByBookingId(saved.getId());
        assertThat(details).hasSize(1);
        Long detailId = details.get(0).getId();

        // Xóa phòng khỏi danh sách chờ -> hoàn đủ 200 điểm + tạo giao dịch REFUND
        mockMvc.perform(delete("/api/bookings/{code}/items/{detailId}", bookingCode, detailId)
                .cookie(goldCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true));

        Booking cancelled = bookingRepository.findByBookingCode(bookingCode).orElseThrow();
        assertThat(cancelled.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(cancelled.getPointsReserved()).isFalse();

        Customer afterRefund = customerRepository.findByAccountId(custAcc.getId()).orElseThrow();
        assertThat(afterRefund.getSafeLoyaltyPoints()).isEqualTo(650);

        List<LoyaltyTransaction> txs = transactionRepository.findTop30ByCustomerIdOrderByCreatedAtDescIdDesc(afterRefund.getId());
        assertThat(txs).anyMatch(t -> t.getTransactionType() == LoyaltyTransactionType.REDEEM && t.getPointsDelta() == -200);
        assertThat(txs).anyMatch(t -> t.getTransactionType() == LoyaltyTransactionType.REFUND && t.getPointsDelta() == 200);
    }

    @Test
    @Order(3)
    @DisplayName("VIP03: Lễ tân xem quyền lợi hạng, tất toán khấu trừ Service Credit và tự động nâng hạng GOLD -> PLATINUM")
    void shouldDeductServiceCreditAtReceptionAndAutoUpgradeTier() throws Exception {
        RoomType dnSup = findRoomType("CN-DANANG", "DN-SUP");
        Cookie goldCookie = loginAs("customer1", "123456");

        LocalDate checkIn = LocalDate.now().plusDays(45);
        LocalDate checkOut = checkIn.plusDays(4); // 4 đêm x 1.080.000 = 4.320.000 đ

        String holdPayload = String.format(
            "{\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\"}",
            dnSup.getBranch().getId(), dnSup.getId(), checkIn, checkOut
        );
        MvcResult holdRes = mockMvc.perform(post("/api/bookings/hold")
                .cookie(goldCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(holdPayload))
            .andExpect(status().isOk())
            .andReturn();
        String holdId = objectMapper.readTree(holdRes.getResponse().getContentAsString())
            .path("data").path("holdSessionId").asText();

        String createPayload = String.format(
            "{\"holdSessionId\":\"%s\",\"branchId\":%d,\"roomTypeId\":%d,\"quantity\":1,\"numGuests\":2,"
                + "\"checkInDate\":\"%s\",\"checkOutDate\":\"%s\","
                + "\"customerName\":\"Hoàng Văn Khách\",\"customerEmail\":\"khach1@gmail.com\","
                + "\"customerPhone\":\"0912345678\",\"customerIdentityCard\":\"001200000123\","
                + "\"requestFlexibleHours\":true}",
            holdId, dnSup.getBranch().getId(), dnSup.getId(), checkIn, checkOut
        );
        MvcResult createRes = mockMvc.perform(post("/api/bookings/create")
                .cookie(goldCookie)
                .contentType(MediaType.APPLICATION_JSON)
                .content(createPayload))
            .andExpect(status().isCreated())
            .andReturn();

        String bookingCode = objectMapper.readTree(createRes.getResponse().getContentAsString())
            .path("data").path("bookingCode").asText();
        Booking booking = bookingRepository.findByBookingCode(bookingCode).orElseThrow();

        // Xác nhận Front Office hiển thị hạng GOLD và Credit 300.000 đ
        Page<ReceptionBookingDTO> receptionPage = frontOfficeService.searchBookings(
            dnSup.getBranch().getId(), null, null, bookingCode, 0, 10
        );
        assertThat(receptionPage.getContent()).hasSize(1);
        ReceptionBookingDTO dto = receptionPage.getContent().get(0);
        assertThat(dto.vipRankLabel()).isEqualTo("GOLD");
        assertThat(dto.serviceCreditGranted()).isEqualByComparingTo("300000");

        // Tất toán cộng thêm 7.600.000 đ dịch vụ Spa/Nhà hàng -> trừ 300.000 đ credit -> tổng chi tiêu vượt 30tr -> nâng lên PLATINUM
        Booking settled = frontOfficeService.applyServiceCreditAndCompleteStay(booking.getId(), new BigDecimal("7600000"));
        assertThat(settled.getStatus()).isEqualTo(BookingStatus.CHECKED_OUT);
        assertThat(settled.getLoyaltyRewarded()).isTrue();

        Invoice invoice = invoiceRepository.findByBookingId(booking.getId()).orElseThrow();
        assertThat(invoice.getServiceCreditApplied()).isEqualByComparingTo("300000");
        assertThat(invoice.getTotalAmount()).isEqualByComparingTo("11620000");
        assertThat(invoice.getRemainingAmount()).isEqualByComparingTo("0");
        assertThat(invoice.getStatus()).isEqualTo(InvoiceStatus.PAID);

        Account custAcc = accountRepository.findByUsername("customer1").orElseThrow();
        Customer upgraded = customerRepository.findByAccountId(custAcc.getId()).orElseThrow();
        assertThat(upgraded.getSafeTotalSpent()).isEqualByComparingTo("30120000");
        assertThat(upgraded.getVipRank()).isEqualTo(VipRank.PLATINUM);
    }

    @Test
    @Order(4)
    @DisplayName("VIP04: Hồ sơ hội viên khách hàng, cấu hình chuỗi Admin và tùy chỉnh/khôi phục chi nhánh Manager")
    void shouldEnforcePermissionsAndPersistAdminAndBranchPolicyChanges() throws Exception {
        Cookie custCookie = loginAs("customer1", "123456");
        Cookie adminCookie = loginAs("admin", "123456");
        Cookie managerDnCookie = loginAs("manager_dn", "123456");

        // 1. Customer xem hồ sơ hội viên & bị chặn trang quản trị chính sách
        mockMvc.perform(get("/customer/profile").cookie(custCookie))
            .andExpect(status().isOk())
            .andExpect(view().name("customer/profile"))
            .andExpect(model().attributeExists("loyalty"));

        mockMvc.perform(get("/admin/vip-policy").cookie(custCookie))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/manager/vip-policy").cookie(custCookie))
            .andExpect(status().isForbidden());

        // 2. Admin cấu hình lại chính sách toàn chuỗi cho hạng SILVER -> 7%
        mockMvc.perform(get("/admin/vip-policy").cookie(adminCookie))
            .andExpect(status().isOk())
            .andExpect(view().name("admin/vip-policy"))
            .andExpect(model().attributeExists("policies"));

        mockMvc.perform(post("/admin/vip-policy/save")
                .cookie(adminCookie)
                .with(csrf())
                .param("vipRank", "SILVER")
                .param("tierName", "Silver Member")
                .param("minTotalSpent", "5000000")
                .param("discountPercent", "7.00")
                .param("pointsMultiplier", "1.20")
                .param("pointRedeemValueVnd", "1000")
                .param("redeemMaxPercent", "20")
                .param("serviceCreditAmount", "50000")
                .param("flexibleHours", "1")
                .param("allowFreeUpgrade", "false")
                .param("blockDiscountOnSeasonal", "true")
                .param("seasonalBonusPoints", "180")
                .param("seasonalBonusCredit", "120000")
                .param("perkSummary", "Chính sách Silver chuỗi mới"))
            .andExpect(status().is3xxRedirection());

        HotelBranch hanoi = branchRepository.findByBranchCode("CN-HANOI").orElseThrow();
        HotelBranch danang = branchRepository.findByBranchCode("CN-DANANG").orElseThrow();

        MembershipTierPolicyDTO hnSilver = membershipService.resolveEffectivePolicy(hanoi.getId(), VipRank.SILVER);
        assertThat(hnSilver.getDiscountPercent()).isEqualByComparingTo("7.00");
        assertThat(hnSilver.isOverriddenByBranch()).isFalse();

        // 3. Manager Đà Nẵng tùy chỉnh riêng hạng SILVER -> 9%
        mockMvc.perform(get("/manager/vip-policy").cookie(managerDnCookie))
            .andExpect(status().isOk())
            .andExpect(view().name("manager/vip-policy"));

        mockMvc.perform(post("/manager/vip-policy/save")
                .cookie(managerDnCookie)
                .with(csrf())
                .param("vipRank", "SILVER")
                .param("tierName", "Silver Da Nang Resort")
                .param("minTotalSpent", "5000000")
                .param("discountPercent", "9.00")
                .param("pointsMultiplier", "1.30")
                .param("pointRedeemValueVnd", "1000")
                .param("redeemMaxPercent", "20")
                .param("serviceCreditAmount", "100000")
                .param("flexibleHours", "2")
                .param("allowFreeUpgrade", "false")
                .param("blockDiscountOnSeasonal", "true")
                .param("seasonalBonusPoints", "220")
                .param("seasonalBonusCredit", "150000")
                .param("perkSummary", "Ưu đãi Silver riêng Đà Nẵng"))
            .andExpect(status().is3xxRedirection());

        MembershipTierPolicyDTO dnSilver = membershipService.resolveEffectivePolicy(danang.getId(), VipRank.SILVER);
        assertThat(dnSilver.getDiscountPercent()).isEqualByComparingTo("9.00");
        assertThat(dnSilver.isOverriddenByBranch()).isTrue();
        assertThat(membershipService.resolveEffectivePolicy(hanoi.getId(), VipRank.SILVER).getDiscountPercent())
            .isEqualByComparingTo("7.00");

        // 4. Manager Đà Nẵng khôi phục về mặc định chuỗi -> quay lại 7%
        mockMvc.perform(post("/manager/vip-policy/reset/SILVER")
                .cookie(managerDnCookie)
                .with(csrf()))
            .andExpect(status().is3xxRedirection());

        MembershipTierPolicyDTO dnSilverReset = membershipService.resolveEffectivePolicy(danang.getId(), VipRank.SILVER);
        assertThat(dnSilverReset.getDiscountPercent()).isEqualByComparingTo("7.00");
        assertThat(dnSilverReset.isOverriddenByBranch()).isFalse();
    }
}
