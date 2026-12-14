package com.hotel.chain.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Kết quả trả về khi tạo hoặc kiểm tra phiên giữ phòng tạm thời trong 15 phút.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingHoldResponseDTO {
    private String holdSessionId;
    private Long branchId;
    private String branchName;
    private Long roomTypeId;
    private String roomTypeName;
    private Integer quantity;
    private Integer numGuests;
    private List<Long> lockedRoomIds;
    private List<String> lockedRoomNumbers;
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private long totalNights;
    private BigDecimal nightlyPrice;
    private BigDecimal totalAmount;
    private BigDecimal requiredDeposit;
    private BookingPricingQuoteDTO pricingQuote;
    private LocalDateTime expiresAt;
    private long expiresInSeconds;
}
