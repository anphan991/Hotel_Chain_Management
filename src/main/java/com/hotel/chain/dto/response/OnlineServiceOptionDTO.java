package com.hotel.chain.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OnlineServiceOptionDTO {
    private Long id;
    private String serviceCode;
    private String serviceName;
    private String categoryName;
    private String unit;
    private BigDecimal unitPrice;
}
