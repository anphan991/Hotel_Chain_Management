package com.hotel.chain.dto.request;

import lombok.*;

/**
 * Yêu cầu hủy đơn đặt phòng trực tuyến từ khách hàng (UC14).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CancelBookingRequest {
    private String phone;
    private String reason;
}
