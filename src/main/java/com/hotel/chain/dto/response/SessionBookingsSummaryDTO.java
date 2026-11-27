package com.hotel.chain.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Tổng hợp toàn bộ các phòng đã đặt (trạng thái PENDING) đang chờ thanh toán cọc 1 lần.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SessionBookingsSummaryDTO {

    @Builder.Default
    private List<BookedRoomItemDTO> items = new ArrayList<>();

    @Builder.Default
    private List<String> bookingCodes = new ArrayList<>();

    private int roomCount;
    private BigDecimal totalAmount;
    private BigDecimal totalDeposit;
}
