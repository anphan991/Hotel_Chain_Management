package com.hotel.chain.dto.response;

import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.entity.enums.VipRank;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Thông tin chi tiết đơn đặt phòng trực tuyến sau khi khởi tạo ở trạng thái PENDING.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OnlineBookingResponseDTO {
    private Long bookingId;
    private String bookingCode;
    private String holdSessionId;
    private Long branchId;
    private String branchName;
    private String branchAddress;
    private String branchPhone;
    private Long roomTypeId;
    private String roomTypeName;
    private Integer quantity;
    private Integer numGuests;
    private List<String> roomNumbers;
    private String customerName;
    private String customerPhone;
    private String customerEmail;
    private String customerIdentityCard;
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private long totalNights;
    private BigDecimal nightlyPrice;
    private BigDecimal totalAmount;
    private BigDecimal depositAmount;
    private BookingStatus status;
    private String statusLabel;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;

    @Builder.Default
    private List<BookedRoomItemDTO> bookedItems = new ArrayList<>();

    @Builder.Default
    private List<BookedRoomItemDTO> allSessionItems = new ArrayList<>();

    @Builder.Default
    private List<String> allSessionBookingCodes = new ArrayList<>();

    private BigDecimal combinedTotalAmount;
    private BigDecimal combinedDepositAmount;

    private VipRank appliedVipRank;
    private String tierName;
    private BigDecimal tierDiscountPercent;
    private BigDecimal tierDiscountAmount;
    private Integer pointsUsed;
    private BigDecimal pointsDiscountAmount;
    private Boolean seasonalDiscountBlocked;
    private Integer seasonalBonusPoints;
    private BigDecimal serviceCreditGranted;
    private Integer flexibleHoursGranted;
    private Boolean upgradeEligible;
    private String requestedPerks;

    private boolean canCancelOnline;
    private boolean refundEligibleIfCancelledNow;
    private LocalDateTime freeCancellationDeadline;

    private boolean canWriteReview;
    private boolean hasReview;
    private Integer reviewStars;
    private String reviewStatus;

    @Builder.Default
    private BigDecimal serviceChargeTotal = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal serviceCreditApplied = BigDecimal.ZERO;

    @Builder.Default
    private List<BookingServiceItemDTO> selectedServices = new ArrayList<>();
}
