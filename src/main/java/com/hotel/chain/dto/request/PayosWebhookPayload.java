package com.hotel.chain.dto.request;

import lombok.*;

import java.util.Map;

/**
 * Payload webhook chuẩn PayOS gửi về POST /api/payments/payos-webhook.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayosWebhookPayload {
    private String code;
    private String desc;
    private Boolean success;
    private Map<String, Object> data;
    private String signature;
}
