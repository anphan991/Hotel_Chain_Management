package com.hotel.chain.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Trạng thái thanh toán realtime phục vụ polling từ trang QR PayOS.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingStatusResponseDTO {
    private String bookingCode;

    @Builder.Default
    private List<String> bookingCodes = new ArrayList<>();

    private Long orderCode;
    private String status;
    private boolean paid;
    private boolean paymentLocked;
    private LocalDateTime lockExpiresAt;
    private long expiresInSeconds;
    private BigDecimal depositAmount;
    private BigDecimal totalAmount;
    private String redirectUrl;
    private String message;
}
