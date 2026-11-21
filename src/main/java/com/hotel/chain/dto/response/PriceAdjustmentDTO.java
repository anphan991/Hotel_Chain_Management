package com.hotel.chain.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PriceAdjustmentDTO {
    private Long id;
    private String priceName;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal price;
}
