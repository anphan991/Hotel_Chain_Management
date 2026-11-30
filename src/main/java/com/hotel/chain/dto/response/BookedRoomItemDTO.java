package com.hotel.chain.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Chi tiết từng phòng vật lý đang ở trạng thái chờ thanh toán trong giỏ Phòng Đã Đặt.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookedRoomItemDTO {
    private Long detailId;
    private String bookingCode;
    private Long branchId;
    private String branchName;
    private Long roomId;
    private String roomNumber;
    private Long roomTypeId;
    private String roomTypeName;
    private String imageUrl;
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private long totalNights;
    private Integer numGuests;
    private BigDecimal pricePerNight;
    private BigDecimal lineTotal;
    private BigDecimal lineDeposit;
}
