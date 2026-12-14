package com.hotel.chain.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MembershipQuoteRequest {

    private Long branchId;

    @NotNull(message = "Thiếu mã hạng phòng")
    private Long roomTypeId;

    @NotNull(message = "Thiếu ngày nhận phòng")
    private LocalDate checkInDate;

    @NotNull(message = "Thiếu ngày trả phòng")
    private LocalDate checkOutDate;

    @Min(1)
    @Builder.Default
    private Integer quantity = 1;

    @Min(1)
    @Builder.Default
    private Integer numGuests = 2;

    @Min(0)
    @Builder.Default
    private Integer pointsToRedeem = 0;

    @Valid
    @Builder.Default
    private List<OnlineServiceSelectionRequest> selectedServices = new ArrayList<>();
}
