package com.hotel.chain.dto.response;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HotelServiceResponse {
    private Long id;
    private Long branchId;
    private String branchName;
    private Long categoryId;
    private String categoryName;
    private String serviceCode;
    private String serviceName;
    private String unit;
    private BigDecimal unitPrice;
    private Boolean isActive;
}
