package com.hotel.chain.mapper;

import com.hotel.chain.dto.response.*;
import com.hotel.chain.entity.*;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.VipRank;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class BookingMapperTest {

    private static final LocalDate CHECK_IN = LocalDate.of(2026, 12, 20);
    private static final LocalDate CHECK_OUT = LocalDate.of(2026, 12, 22);

    private final BookingMapper mapper = new BookingMapper();

    @Test
    void toBookedRoomItemsUsesPrefetchedImagesAndDefaultFallback() {
        HotelBranch branch = branch(1L, "UTEHotel Ha Noi");
        Customer customer = customer(10L, VipRank.GOLD);
        RoomType deluxe = roomType(100L, "Deluxe City View");
        RoomType standard = roomType(101L, "Standard Room");

        Booking booking = booking(50L, "BK-2026-AA11", branch, customer, BookingStatus.PENDING);
        BookingDetail detailWithImage = detail(201L, booking, room(11L, "201", deluxe), "CONFIRMED", new BigDecimal("1500000"), 3);
        BookingDetail detailWithoutImage = detail(202L, booking, room(12L, "102", standard), "CONFIRMED", new BigDecimal("1000000"), null);

        List<BookedRoomItemDTO> items = mapper.toBookedRoomItems(
            List.of(booking),
            Map.of(50L, List.of(detailWithImage, detailWithoutImage)),
            Map.of(100L, "https://cdn.example.com/deluxe.jpg")
        );

        assertThat(items).hasSize(2);
        assertThat(items.get(0).getImageUrl()).isEqualTo("https://cdn.example.com/deluxe.jpg");
        assertThat(items.get(0).getTotalNights()).isEqualTo(2L);
        assertThat(items.get(0).getNumGuests()).isEqualTo(3);
        assertThat(items.get(0).getLineTotal()).isEqualByComparingTo("3000000");
        assertThat(items.get(0).getLineDeposit()).isEqualByComparingTo("1500000");

        assertThat(items.get(1).getImageUrl()).isEqualTo(BookingMapper.DEFAULT_ROOM_IMAGE);
        assertThat(items.get(1).getNumGuests()).isEqualTo(2);
        assertThat(items.get(1).getLineTotal()).isEqualByComparingTo("2000000");
        assertThat(items.get(1).getLineDeposit()).isEqualByComparingTo("1000000");
    }

    @Test
    void toCreatedAndLookupOnlineBookingResponseShareUnifiedFieldMapping() {
        HotelBranch branch = branch(1L, "UTEHotel Da Nang");
        Customer customer = customer(20L, VipRank.PLATINUM);
        RoomType villa = roomType(200L, "Oceanfront Villa");

        Booking booking = booking(60L, "BK-2026-BB22", branch, customer, BookingStatus.CONFIRMED);
        booking.setAppliedVipRank(VipRank.PLATINUM);
        booking.setTierDiscountPercent(new BigDecimal("10.00"));
        booking.setTierDiscountAmount(new BigDecimal("400000"));
        booking.setServiceCreditGranted(new BigDecimal("200000"));
        booking.setTotalAmount(new BigDecimal("3600000"));
        booking.setDepositAmount(new BigDecimal("1800000"));

        BookingDetail activeDetail = detail(301L, booking, room(21L, "V01", villa), "CONFIRMED", new BigDecimal("2000000"), 2);
        BookingDetail cancelledDetail = detail(302L, booking, room(22L, "V02", villa), "CANCELLED", new BigDecimal("2000000"), 2);
        ServiceUsage spa1 = serviceUsage(1L, activeDetail, "Spa", "lan", 1, new BigDecimal("150000"));
        ServiceUsage spa2 = serviceUsage(1L, activeDetail, "Spa", "lan", 2, new BigDecimal("150000"));

        LocalDateTime now = CHECK_IN.atTime(14, 0).minusHours(72);
        OnlineBookingResponseDTO lookupDto = mapper.toOnlineBookingResponseDto(
            booking,
            List.of(activeDetail, cancelledDetail),
            List.of(spa1, spa2),
            Map.of(200L, "https://cdn.example.com/villa.jpg"),
            now
        );

        assertThat(lookupDto.getBookingId()).isEqualTo(60L);
        assertThat(lookupDto.getBranchAddress()).isEqualTo("123 Le Loi, Da Nang");
        assertThat(lookupDto.getRoomNumbers()).containsExactly("V01");
        assertThat(lookupDto.getStatusLabel()).isEqualTo("Đã xác nhận đặt phòng");
        assertThat(lookupDto.isCanCancelOnline()).isTrue();
        assertThat(lookupDto.isRefundEligibleIfCancelledNow()).isTrue();
        assertThat(lookupDto.getFreeCancellationDeadline()).isEqualTo(CHECK_IN.atTime(14, 0).minusHours(48));
        assertThat(lookupDto.getServiceChargeTotal()).isEqualByComparingTo("450000");
        assertThat(lookupDto.getServiceCreditApplied()).isEqualByComparingTo("200000");
        assertThat(lookupDto.getSelectedServices()).hasSize(1);
        assertThat(lookupDto.getSelectedServices().get(0).getQuantity()).isEqualTo(3);
        assertThat(lookupDto.getSelectedServices().get(0).getTotalPrice()).isEqualByComparingTo("450000");

        LocalDateTime holdExpiresAt = now.plusMinutes(15);
        SessionBookingsSummaryDTO summary = mapper.toSessionBookingsSummaryDto(
            lookupDto.getBookedItems(),
            List.of("BK-2026-BB22", "BK-2026-CC33"),
            new BigDecimal("5000000.4"),
            new BigDecimal("2500000.6")
        );
        OnlineBookingResponseDTO createdDto = mapper.toCreatedOnlineBookingResponseDto(
            booking,
            List.of(activeDetail),
            villa,
            2,
            new BigDecimal("2000000"),
            "HOLD-ABC123-20261220",
            holdExpiresAt,
            summary,
            List.of(spa1, spa2),
            Map.of(200L, "https://cdn.example.com/villa.jpg")
        );

        assertThat(createdDto.getHoldSessionId()).isEqualTo("HOLD-ABC123-20261220");
        assertThat(createdDto.getExpiresAt()).isEqualTo(holdExpiresAt);
        assertThat(createdDto.getAllSessionBookingCodes()).containsExactly("BK-2026-BB22", "BK-2026-CC33");
        assertThat(createdDto.getCombinedTotalAmount()).isEqualByComparingTo("5000000");
        assertThat(createdDto.getCombinedDepositAmount()).isEqualByComparingTo("2500001");
        assertThat(createdDto.isCanCancelOnline()).isFalse();
    }

    @Test
    void mapsPrefillHoldSnapshotAndStatusLabels() {
        Customer customer = customer(77L, null);
        customer.setLoyaltyPoints(120);
        customer.setTotalSpent(new BigDecimal("9500000"));
        MembershipTierPolicyDTO policy = MembershipTierPolicyDTO.builder()
            .tierName("Hội viên Tiêu chuẩn")
            .discountPercent(new BigDecimal("5.00"))
            .build();

        CustomerPrefillDTO customerPrefill = mapper.toCustomerPrefillDto(customer, policy);
        assertThat(customerPrefill.getVipRankLabel()).isEqualTo("STANDARD");
        assertThat(customerPrefill.getVipRankDisplayName()).isEqualTo("Hội viên Tiêu chuẩn");
        assertThat(customerPrefill.getDiscountPercent()).isEqualTo(5.0);
        assertThat(customerPrefill.getLoyaltyPoints()).isEqualTo(120);

        Account account = Account.builder()
            .fullName("Tran Minh")
            .phone("0909000111")
            .email("minh@example.com")
            .build();
        CustomerPrefillDTO accountPrefill = mapper.toAccountPrefillDto(account, policy);
        assertThat(accountPrefill.getCustomerId()).isNull();
        assertThat(accountPrefill.getLoyaltyPoints()).isZero();
        assertThat(accountPrefill.getTotalSpent()).isEqualByComparingTo("0");

        LocalDateTime now = LocalDateTime.of(2026, 12, 10, 10, 0);
        BookingHoldResponseDTO holdDto = mapper.toHoldResponseDto(
            new BookingMapper.HoldSnapshot(
                "HOLD-1", 1L, "UTEHotel", 2L, "Suite", 1, 2,
                List.of(9L), List.of("301"), CHECK_IN, CHECK_OUT, 2L,
                new BigDecimal("2000000"), new BigDecimal("4000000"), new BigDecimal("2000000"),
                null, now.minusSeconds(10)
            ),
            now
        );
        assertThat(holdDto.getExpiresInSeconds()).isZero();
        assertThat(mapper.resolveBookingStatusLabel(BookingStatus.CHECKED_OUT)).isEqualTo("Đã trả phòng");
    }

    private HotelBranch branch(Long id, String name) {
        HotelBranch branch = new HotelBranch();
        branch.setId(id);
        branch.setBranchName(name);
        branch.setAddress("123 Le Loi");
        branch.setCity("Da Nang");
        branch.setPhone("02363888999");
        return branch;
    }

    private Customer customer(Long id, VipRank rank) {
        Customer c = Customer.builder()
            .fullName("Nguyen Van A")
            .phone("0901234567")
            .email("a@example.com")
            .identityCard("079090001234")
            .vipRank(rank)
            .build();
        c.setId(id);
        return c;
    }

    private RoomType roomType(Long id, String name) {
        RoomType rt = RoomType.builder().typeName(name).build();
        rt.setId(id);
        return rt;
    }

    private Room room(Long id, String number, RoomType rt) {
        Room r = Room.builder().roomNumber(number).roomType(rt).build();
        r.setId(id);
        return r;
    }

    private Booking booking(Long id, String code, HotelBranch branch, Customer customer, BookingStatus status) {
        Booking b = Booking.builder()
            .bookingCode(code)
            .branch(branch)
            .customer(customer)
            .checkInDate(CHECK_IN)
            .checkOutDate(CHECK_OUT)
            .status(status)
            .totalAmount(new BigDecimal("4000000"))
            .depositAmount(new BigDecimal("2000000"))
            .build();
        b.setId(id);
        return b;
    }

    private BookingDetail detail(
        Long id,
        Booking booking,
        Room room,
        String status,
        BigDecimal pricePerNight,
        Integer numGuests
    ) {
        BookingDetail detail = BookingDetail.builder()
            .booking(booking)
            .room(room)
            .status(status)
            .pricePerNight(pricePerNight)
            .numGuests(numGuests)
            .build();
        detail.setId(id);
        return detail;
    }

    private ServiceUsage serviceUsage(
        Long serviceId,
        BookingDetail detail,
        String serviceName,
        String unit,
        int qty,
        BigDecimal unitPrice
    ) {
        HotelService service = HotelService.builder()
            .serviceName(serviceName)
            .unit(unit)
            .unitPrice(unitPrice)
            .build();
        service.setId(serviceId);
        return ServiceUsage.builder()
            .bookingDetail(detail)
            .service(service)
            .quantity(qty)
            .unitPrice(unitPrice)
            .totalPrice(unitPrice.multiply(BigDecimal.valueOf(qty)))
            .build();
    }
}
