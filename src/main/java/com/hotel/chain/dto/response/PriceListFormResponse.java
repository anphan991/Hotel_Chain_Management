package com.hotel.chain.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PriceListFormResponse {
    private Long id;
    private Long roomTypeId;
    private String roomTypeName;
    private String priceName;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal price;
    private Boolean isActive;
    private boolean isCurrentlyEffective; // Có đang hiệu lực tại thời điểm hôm nay không
}
