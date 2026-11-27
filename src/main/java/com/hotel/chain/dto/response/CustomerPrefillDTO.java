package com.hotel.chain.dto.response;

import lombok.*;

/**
 * Dữ liệu hồ sơ khách hàng dùng để tự động điền trên màn hình đặt phòng BK01.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerPrefillDTO {
    private Long customerId;
    private String fullName;
    private String phone;
    private String email;
    private String identityCard;
    private String vipRankLabel;
    private double discountPercent;
}
