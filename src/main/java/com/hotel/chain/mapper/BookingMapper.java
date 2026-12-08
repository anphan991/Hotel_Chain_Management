package com.hotel.chain.mapper;

import com.hotel.chain.dto.response.*;
import com.hotel.chain.entity.*;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.VipRank;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Manual mapper chuyển đổi Entity/Domain sang DTO cho luồng đặt phòng trực tuyến (BK01-BK04).
 * Thuần Java + {@code @Builder}, tuyệt đối không inject Repository hay thực hiện nghiệp vụ.
 */
@Component
public class BookingMapper {

    public static final BigDecimal ONLINE_DEPOSIT_RATE = new BigDecimal("0.50");
    public static final String DEFAULT_ROOM_IMAGE =
        "https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=400&q=80";

    /**
     * Ảnh chụp dữ liệu giữ phòng từ bộ nhớ tạm của Service để map sang {@link BookingHoldResponseDTO}.
     */
    public record HoldSnapshot(
        String holdSessionId,
        Long branchId,
        String branchName,
        Long roomTypeId,
        String roomTypeName,
        Integer quantity,
        Integer numGuests,
        List<Long> lockedRoomIds,
        List<String> lockedRoomNumbers,
        LocalDate checkInDate,
        LocalDate checkOutDate,
        long totalNights,
        BigDecimal nightlyPrice,
        BigDecimal totalAmount,
        BigDecimal requiredDeposit,
        BookingPricingQuoteDTO pricingQuote,
        LocalDateTime expiresAt
    ) {
    }

    /**
     * Hợp nhất logic chuyển danh sách booking/chi tiết phòng sang {@link BookedRoomItemDTO}.
     * Map ảnh đại diện {@code primaryImageByRoomType} được Service truy vấn trước để tránh query trong mapper.
     */
    public List<BookedRoomItemDTO> toBookedRoomItems(
        List<Booking> bookings,
        Map<Long, List<BookingDetail>> activeDetailsByBookingId,
        Map<Long, String> primaryImageByRoomType
    ) {
        if (bookings == null || bookings.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, List<BookingDetail>> safeDetailsByBooking = activeDetailsByBookingId != null
            ? activeDetailsByBookingId
            : Collections.emptyMap();
        Map<Long, String> safeImages = primaryImageByRoomType != null
            ? primaryImageByRoomType
            : Collections.emptyMap();

        List<BookedRoomItemDTO> items = new ArrayList<>();
        for (Booking booking : bookings) {
            if (booking == null) {
                continue;
            }
            List<BookingDetail> details = safeDetailsByBooking.getOrDefault(booking.getId(), Collections.emptyList());
            if (details.isEmpty()) {
                continue;
            }
            long nights = computeNights(booking);
            for (BookingDetail detail : details) {
                items.add(toBookedRoomItemDto(booking, detail, nights, safeImages));
            }
        }
        return items;
    }

    public List<BookedRoomItemDTO> toBookedRoomItems(
        Booking booking,
        List<BookingDetail> details,
        Map<Long, String> primaryImageByRoomType
    ) {
        if (booking == null || details == null || details.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, String> safeImages = primaryImageByRoomType != null
            ? primaryImageByRoomType
            : Collections.emptyMap();
        long nights = computeNights(booking);
        List<BookedRoomItemDTO> items = new ArrayList<>(details.size());
        for (BookingDetail detail : details) {
            items.add(toBookedRoomItemDto(booking, detail, nights, safeImages));
        }
        return items;
    }

    private BookedRoomItemDTO toBookedRoomItemDto(
        Booking booking,
        BookingDetail detail,
        long nights,
        Map<Long, String> primaryImageByRoomType
    ) {
        Room room = detail.getRoom();
        RoomType roomType = room.getRoomType();
        BigDecimal pricePerNight = safeAmount(detail.getPricePerNight());
        BigDecimal lineTotal = pricePerNight
            .multiply(BigDecimal.valueOf(nights))
            .setScale(0, RoundingMode.HALF_UP);
        BigDecimal lineDeposit = lineTotal
            .multiply(ONLINE_DEPOSIT_RATE)
            .setScale(0, RoundingMode.HALF_UP);

        return BookedRoomItemDTO.builder()
            .detailId(detail.getId())
            .bookingCode(booking.getBookingCode())
            .branchId(booking.getBranch().getId())
            .branchName(booking.getBranch().getBranchName())
            .roomId(room.getId())
            .roomNumber(room.getRoomNumber())
            .roomTypeId(roomType.getId())
            .roomTypeName(roomType.getTypeName())
            .imageUrl(primaryImageByRoomType.getOrDefault(roomType.getId(), DEFAULT_ROOM_IMAGE))
            .checkInDate(booking.getCheckInDate())
            .checkOutDate(booking.getCheckOutDate())
            .totalNights(nights)
            .numGuests(detail.getNumGuests() != null ? detail.getNumGuests() : 2)
            .pricePerNight(pricePerNight)
            .lineTotal(lineTotal)
            .lineDeposit(lineDeposit)
            .build();
    }

    /**
     * Map đơn vừa tạo trong phiên giữ phòng sang {@link OnlineBookingResponseDTO}.
     */
    public OnlineBookingResponseDTO toCreatedOnlineBookingResponseDto(
        Booking savedBooking,
        List<BookingDetail> savedDetails,
        RoomType roomType,
        Integer requestedGuests,
        BigDecimal nightlyPrice,
        String holdSessionId,
        LocalDateTime holdExpiresAt,
        SessionBookingsSummaryDTO sessionSummary,
        List<ServiceUsage> bookingUsages,
        Map<Long, String> primaryImageByRoomType
    ) {
        List<BookingDetail> safeDetails = savedDetails != null ? savedDetails : Collections.emptyList();
        List<BookedRoomItemDTO> bookedItems = toBookedRoomItems(savedBooking, safeDetails, primaryImageByRoomType);
        List<BookedRoomItemDTO> allSessionItems = sessionSummary != null && sessionSummary.getItems() != null
            ? sessionSummary.getItems()
            : bookedItems;
        List<String> allSessionCodes = sessionSummary != null && sessionSummary.getBookingCodes() != null
            ? sessionSummary.getBookingCodes()
            : List.of(savedBooking.getBookingCode());
        BigDecimal combinedTotal = sessionSummary != null
            ? sessionSummary.getTotalAmount()
            : savedBooking.getTotalAmount();
        BigDecimal combinedDeposit = sessionSummary != null
            ? sessionSummary.getTotalDeposit()
            : savedBooking.getDepositAmount();

        return buildOnlineBookingResponseDto(
            savedBooking,
            safeDetails,
            roomType,
            requestedGuests,
            nightlyPrice,
            holdSessionId,
            holdExpiresAt,
            bookedItems,
            allSessionItems,
            allSessionCodes,
            combinedTotal,
            combinedDeposit,
            false,
            false,
            null,
            bookingUsages
        );
    }

    /**
     * Map đơn đặt phòng đã lưu sang {@link OnlineBookingResponseDTO} (chi tiết, lịch sử, tra cứu).
     */
    public OnlineBookingResponseDTO toOnlineBookingResponseDto(
        Booking booking,
        List<BookingDetail> rawDetails,
        List<ServiceUsage> serviceUsages,
        Map<Long, String> primaryImageByRoomType,
        LocalDateTime now
    ) {
        List<BookingDetail> safeRaw = rawDetails != null ? rawDetails : Collections.emptyList();
        List<BookingDetail> activeDetails = safeRaw.stream()
            .filter(d -> !"CANCELLED".equalsIgnoreCase(d.getStatus()))
            .toList();
        List<BookingDetail> displayDetails = (!activeDetails.isEmpty() || booking.getStatus() != BookingStatus.CANCELLED)
            ? activeDetails
            : safeRaw;

        RoomType firstRoomType = displayDetails.isEmpty() ? null : displayDetails.get(0).getRoom().getRoomType();
        List<BookedRoomItemDTO> bookedItems = toBookedRoomItems(booking, displayDetails, primaryImageByRoomType);
        BigDecimal nightlyPrice = displayDetails.isEmpty()
            ? BigDecimal.ZERO
            : safeAmount(displayDetails.get(0).getPricePerNight());
        int numGuests = displayDetails.isEmpty() || displayDetails.get(0).getNumGuests() == null
            ? 2
            : displayDetails.get(0).getNumGuests();

        boolean canCancelOnline = booking.getStatus() == BookingStatus.PENDING
            || booking.getStatus() == BookingStatus.CONFIRMED;
        LocalDateTime freeDeadline = booking.getCheckInDate() != null
            ? booking.getCheckInDate().atTime(14, 0).minusHours(48)
            : null;
        LocalDateTime referenceTime = now != null ? now : LocalDateTime.now();
        boolean refundEligibleIfCancelledNow = booking.getStatus() == BookingStatus.CONFIRMED
            && freeDeadline != null
            && !referenceTime.isAfter(freeDeadline);

        return buildOnlineBookingResponseDto(
            booking,
            displayDetails,
            firstRoomType,
            numGuests,
            nightlyPrice,
            null,
            null,
            bookedItems,
            bookedItems,
            List.of(booking.getBookingCode()),
            booking.getTotalAmount(),
            booking.getDepositAmount(),
            canCancelOnline,
            refundEligibleIfCancelledNow,
            freeDeadline,
            serviceUsages
        );
    }

    private OnlineBookingResponseDTO buildOnlineBookingResponseDto(
        Booking booking,
        List<BookingDetail> displayDetails,
        RoomType roomType,
        int numGuests,
        BigDecimal nightlyPrice,
        String holdSessionId,
        LocalDateTime expiresAt,
        List<BookedRoomItemDTO> bookedItems,
        List<BookedRoomItemDTO> allSessionItems,
        List<String> allSessionBookingCodes,
        BigDecimal combinedTotalAmount,
        BigDecimal combinedDepositAmount,
        boolean canCancelOnline,
        boolean refundEligibleIfCancelledNow,
        LocalDateTime freeCancellationDeadline,
        List<ServiceUsage> serviceUsages
    ) {
        HotelBranch branch = booking.getBranch();
        Customer customer = booking.getCustomer();
        List<String> roomNumbers = bookedItems.stream()
            .map(BookedRoomItemDTO::getRoomNumber)
            .toList();
        long nights = computeNights(booking);
        BigDecimal totalServiceCharge = sumServiceUsages(serviceUsages);
        BigDecimal appliedServiceCredit = totalServiceCharge.min(safeAmount(booking.getServiceCreditGranted()));

        return OnlineBookingResponseDTO.builder()
            .bookingId(booking.getId())
            .bookingCode(booking.getBookingCode())
            .holdSessionId(holdSessionId)
            .branchId(branch.getId())
            .branchName(branch.getBranchName())
            .branchAddress(branch.getAddress() + ", " + branch.getCity())
            .branchPhone(branch.getPhone())
            .roomTypeId(roomType != null ? roomType.getId() : null)
            .roomTypeName(roomType != null ? roomType.getTypeName() : "Hạng phòng tiêu chuẩn")
            .quantity(Math.max(1, displayDetails.size()))
            .numGuests(numGuests)
            .roomNumbers(roomNumbers)
            .customerName(customer.getFullName())
            .customerPhone(customer.getPhone())
            .customerEmail(customer.getEmail())
            .customerIdentityCard(customer.getIdentityCard())
            .checkInDate(booking.getCheckInDate())
            .checkOutDate(booking.getCheckOutDate())
            .totalNights(nights)
            .nightlyPrice(nightlyPrice)
            .totalAmount(booking.getTotalAmount())
            .depositAmount(booking.getDepositAmount())
            .status(booking.getStatus())
            .statusLabel(resolveBookingStatusLabel(booking.getStatus()))
            .notes(booking.getNotes())
            .createdAt(booking.getCreatedAt())
            .expiresAt(expiresAt)
            .bookedItems(bookedItems)
            .allSessionItems(allSessionItems)
            .allSessionBookingCodes(allSessionBookingCodes)
            .combinedTotalAmount(combinedTotalAmount)
            .combinedDepositAmount(combinedDepositAmount)
            .appliedVipRank(booking.getAppliedVipRank())
            .tierName(booking.getAppliedVipRank() != null ? booking.getAppliedVipRank().getDisplayName() : "Khách vãng lai")
            .tierDiscountPercent(booking.getTierDiscountPercent())
            .tierDiscountAmount(booking.getTierDiscountAmount())
            .pointsUsed(booking.getPointsUsed())
            .pointsDiscountAmount(booking.getPointsDiscountAmount())
            .seasonalDiscountBlocked(booking.getSeasonalDiscountBlocked())
            .seasonalBonusPoints(booking.getSeasonalBonusPoints())
            .serviceCreditGranted(booking.getServiceCreditGranted())
            .flexibleHoursGranted(booking.getFlexibleHoursGranted())
            .upgradeEligible(booking.getUpgradeEligible())
            .requestedPerks(booking.getRequestedPerks())
            .canCancelOnline(canCancelOnline)
            .refundEligibleIfCancelledNow(refundEligibleIfCancelledNow)
            .freeCancellationDeadline(freeCancellationDeadline)
            .serviceChargeTotal(totalServiceCharge)
            .serviceCreditApplied(appliedServiceCredit)
            .selectedServices(toBookingServiceItems(serviceUsages))
            .build();
    }

    public List<BookingServiceItemDTO> toBookingServiceItems(List<ServiceUsage> usages) {
        if (usages == null || usages.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, BookingServiceItemDTO> grouped = new LinkedHashMap<>();
        for (ServiceUsage u : usages) {
            if (u.getService() == null) {
                continue;
            }
            Long svcId = u.getService().getId();
            int qty = u.getQuantity() != null ? u.getQuantity() : 1;
            BigDecimal lineTotal = safeAmount(u.getTotalPrice());
            grouped.compute(svcId, (k, existing) -> {
                if (existing == null) {
                    return BookingServiceItemDTO.builder()
                        .serviceId(svcId)
                        .serviceName(u.getService().getServiceName())
                        .unit(u.getService().getUnit())
                        .quantity(qty)
                        .unitPrice(safeAmount(u.getUnitPrice()))
                        .totalPrice(lineTotal)
                        .build();
                }
                existing.setQuantity(existing.getQuantity() + qty);
                existing.setTotalPrice(safeAmount(existing.getTotalPrice()).add(lineTotal));
                return existing;
            });
        }
        return new ArrayList<>(grouped.values());
    }

    public CustomerPrefillDTO toCustomerPrefillDto(Customer customer, MembershipTierPolicyDTO chainPolicy) {
        if (customer == null) {
            return null;
        }
        VipRank rank = customer.getVipRank() != null ? customer.getVipRank() : VipRank.STANDARD;
        String tierName = chainPolicy != null ? chainPolicy.getTierName() : rank.getDisplayName();
        double discountPercent = chainPolicy != null && chainPolicy.getDiscountPercent() != null
            ? chainPolicy.getDiscountPercent().doubleValue()
            : 0.0;

        return CustomerPrefillDTO.builder()
            .customerId(customer.getId())
            .fullName(customer.getFullName())
            .phone(customer.getPhone())
            .email(customer.getEmail())
            .identityCard(customer.getIdentityCard())
            .vipRankLabel(rank.name())
            .vipRankDisplayName(tierName)
            .discountPercent(discountPercent)
            .loyaltyPoints(customer.getSafeLoyaltyPoints())
            .totalSpent(customer.getSafeTotalSpent())
            .build();
    }

    public CustomerPrefillDTO toAccountPrefillDto(Account account, MembershipTierPolicyDTO standardPolicy) {
        if (account == null) {
            return null;
        }
        String tierName = standardPolicy != null ? standardPolicy.getTierName() : VipRank.STANDARD.getDisplayName();
        double discountPercent = standardPolicy != null && standardPolicy.getDiscountPercent() != null
            ? standardPolicy.getDiscountPercent().doubleValue()
            : 0.0;

        return CustomerPrefillDTO.builder()
            .fullName(account.getFullName())
            .phone(account.getPhone())
            .email(account.getEmail())
            .vipRankLabel(VipRank.STANDARD.name())
            .vipRankDisplayName(tierName)
            .discountPercent(discountPercent)
            .loyaltyPoints(0)
            .totalSpent(BigDecimal.ZERO)
            .build();
    }

    public BookingHoldResponseDTO toHoldResponseDto(HoldSnapshot snapshot, LocalDateTime now) {
        if (snapshot == null) {
            return null;
        }
        LocalDateTime referenceTime = now != null ? now : LocalDateTime.now();
        long secondsRemaining = snapshot.expiresAt() != null
            ? Math.max(0L, Duration.between(referenceTime, snapshot.expiresAt()).getSeconds())
            : 0L;

        return BookingHoldResponseDTO.builder()
            .holdSessionId(snapshot.holdSessionId())
            .branchId(snapshot.branchId())
            .branchName(snapshot.branchName())
            .roomTypeId(snapshot.roomTypeId())
            .roomTypeName(snapshot.roomTypeName())
            .quantity(snapshot.quantity())
            .numGuests(snapshot.numGuests())
            .lockedRoomIds(snapshot.lockedRoomIds())
            .lockedRoomNumbers(snapshot.lockedRoomNumbers())
            .checkInDate(snapshot.checkInDate())
            .checkOutDate(snapshot.checkOutDate())
            .totalNights(snapshot.totalNights())
            .nightlyPrice(snapshot.nightlyPrice())
            .totalAmount(snapshot.totalAmount())
            .requiredDeposit(snapshot.requiredDeposit())
            .pricingQuote(snapshot.pricingQuote())
            .expiresAt(snapshot.expiresAt())
            .expiresInSeconds(secondsRemaining)
            .build();
    }

    public SessionBookingsSummaryDTO toSessionBookingsSummaryDto(
        List<BookedRoomItemDTO> items,
        List<String> bookingCodes,
        BigDecimal totalAmount,
        BigDecimal totalDeposit
    ) {
        List<BookedRoomItemDTO> safeItems = items != null ? items : Collections.emptyList();
        List<String> safeCodes = bookingCodes != null ? bookingCodes : Collections.emptyList();
        return SessionBookingsSummaryDTO.builder()
            .items(safeItems)
            .bookingCodes(safeCodes)
            .roomCount(safeItems.size())
            .totalAmount(safeAmount(totalAmount).setScale(0, RoundingMode.HALF_UP))
            .totalDeposit(safeAmount(totalDeposit).setScale(0, RoundingMode.HALF_UP))
            .build();
    }

    public String resolveBookingStatusLabel(BookingStatus status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case PENDING -> "Chờ xác nhận dịch vụ";
            case CONFIRMED -> "Đã xác nhận đặt phòng";
            case CHECKED_IN -> "Đang lưu trú";
            case CHECKED_OUT -> "Đã trả phòng";
            case CANCELLED -> "Đã hủy";
        };
    }

    private BigDecimal sumServiceUsages(List<ServiceUsage> usages) {
        if (usages == null || usages.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return usages.stream()
            .map(u -> safeAmount(u.getTotalPrice()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private long computeNights(Booking booking) {
        if (booking.getCheckInDate() == null || booking.getCheckOutDate() == null) {
            return 1L;
        }
        return Math.max(1L, ChronoUnit.DAYS.between(booking.getCheckInDate(), booking.getCheckOutDate()));
    }

    private BigDecimal safeAmount(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
