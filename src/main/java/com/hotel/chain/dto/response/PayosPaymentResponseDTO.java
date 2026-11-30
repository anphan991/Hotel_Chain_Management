package com.hotel.chain.dto.response;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Thông tin phiên thanh toán cọc PayOS (VietQR + Checkout URL + thời hạn giữ phòng 15 phút).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayosPaymentResponseDTO {
    private Long orderCode;
    private String paymentLinkId;
    private String checkoutUrl;
    private String qrCode;
    private BigDecimal amount;
    private BigDecimal totalBookingAmount;
    private String status;
    private boolean sandboxMode;
    private String bankBin;
    private String accountNumber;
    private String accountName;
    private String transferDescription;
    private LocalDateTime lockExpiresAt;
    private long expiresInSeconds;
    private String primaryBookingCode;

    @Builder.Default
    private List<String> bookingCodes = new ArrayList<>();

    private String customerName;
    private String customerEmail;
    private String customerPhone;

    @Builder.Default
    private List<BookedRoomItemDTO> items = new ArrayList<>();

    private String statusMessage;
}
