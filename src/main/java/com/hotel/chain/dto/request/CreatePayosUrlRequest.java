package com.hotel.chain.dto.request;

import lombok.*;

import java.util.List;

/**
 * Request khởi tạo phiên thanh toán PayOS cho 1 hoặc nhiều đơn PENDING đang chờ cọc.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreatePayosUrlRequest {
    private Long bookingId;
    private String bookingCode;
    private List<String> bookingCodes;
    private String returnUrl;
    private String cancelUrl;
}
