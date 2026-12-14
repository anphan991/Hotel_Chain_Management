package com.hotel.chain.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Request tạo phiên giữ phòng tạm thời trong 15 phút (POST /api/bookings/hold).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingHoldRequest {

    private Long branchId;

    @NotNull(message = "Vui lòng chọn hạng phòng")
    private Long roomTypeId;

    @NotNull(message = "Vui lòng chọn số lượng phòng")
    @Min(value = 1, message = "Số lượng phòng tối thiểu là 1")
    @Builder.Default
    private Integer quantity = 1;

    @Min(value = 1, message = "Số khách tối thiểu là 1")
    @Builder.Default
    private Integer numGuests = 2;

    @NotNull(message = "Vui lòng chọn ngày nhận phòng")
    private LocalDate checkInDate;

    @NotNull(message = "Vui lòng chọn ngày trả phòng")
    private LocalDate checkOutDate;

    @Builder.Default
    private String rateType = "STANDARD";

    @Min(value = 0, message = "Số điểm quy đổi không được âm")
    @Builder.Default
    private Integer pointsToRedeem = 0;

    @Valid
    @Builder.Default
    private List<OnlineServiceSelectionRequest> selectedServices = new ArrayList<>();
}
