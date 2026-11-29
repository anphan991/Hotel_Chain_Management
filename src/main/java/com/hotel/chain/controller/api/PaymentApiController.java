package com.hotel.chain.controller.api;

import com.hotel.chain.dto.common.ApiResponse;
import com.hotel.chain.dto.request.CreatePayosUrlRequest;
import com.hotel.chain.dto.request.PayosWebhookPayload;
import com.hotel.chain.dto.response.BookingStatusResponseDTO;
import com.hotel.chain.dto.response.PayosPaymentResponseDTO;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@Tag(name = "PayOS Payment", description = "Tạo mã QR VietQR PayOS, khóa cứng phòng 15 phút khi thanh toán và xử lý Webhook (UC10 / Task B2.2)")
public class PaymentApiController {

    private final PaymentService paymentService;

    public PaymentApiController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/create-payos-url")
    @Operation(summary = "Khóa phòng 15 phút và tạo link thanh toán / mã VietQR PayOS cho tiền cọc")
    public ResponseEntity<ApiResponse<PayosPaymentResponseDTO>> createPayosUrl(
        @RequestBody CreatePayosUrlRequest request,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        HttpServletRequest httpRequest
    ) {
        if (request != null && !StringUtils.hasText(request.getReturnUrl())) {
            String origin = ServletUriComponentsBuilder.fromRequestUri(httpRequest)
                .replacePath(null)
                .replaceQuery(null)
                .build()
                .toUriString();
            if (StringUtils.hasText(origin)) {
                String codeParam = StringUtils.hasText(request.getBookingCode())
                    ? request.getBookingCode().trim()
                    : "";
                if (StringUtils.hasText(codeParam)) {
                    request.setReturnUrl(origin + "/booking/success?bookingCode=" + codeParam);
                    if (!StringUtils.hasText(request.getCancelUrl())) {
                        request.setCancelUrl(origin + "/booking/payment?bookingCode=" + codeParam + "&cancelled=true");
                    }
                }
            }
        }
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        PayosPaymentResponseDTO dto = paymentService.initiatePayosPayment(request, accountId);
        return ResponseEntity.ok(ApiResponse.ok("Khởi tạo phiên thanh toán PayOS thành công", dto));
    }

    @PostMapping("/payos-webhook")
    @Operation(summary = "Webhook nhận thông báo giao dịch thành công từ PayOS (xác thực HMAC-SHA256)")
    public ResponseEntity<Map<String, Object>> handlePayosWebhook(
        @RequestBody PayosWebhookPayload payload
    ) {
        boolean valid = paymentService.processPayosWebhook(payload);
        if (!valid) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of(
                    "success", false,
                    "code", "INVALID_SIGNATURE",
                    "desc", "Chữ ký HMAC-SHA256 webhook PayOS không hợp lệ"
                ));
        }
        return ResponseEntity.ok(Map.of(
            "success", true,
            "code", "00",
            "desc", "Webhook processed successfully"
        ));
    }

    @GetMapping("/status")
    @Operation(summary = "Kiểm tra trạng thái thanh toán cọc theo thời gian thực")
    public ResponseEntity<ApiResponse<BookingStatusResponseDTO>> getPaymentStatus(
        @RequestParam(value = "bookingCode", required = false) String bookingCode,
        @RequestParam(value = "orderCode", required = false) Long orderCode,
        @RequestParam(value = "bookingCodes", required = false) List<String> bookingCodes,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        BookingStatusResponseDTO dto = paymentService.checkAndSyncPaymentStatus(
            bookingCode, orderCode, bookingCodes, accountId
        );
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @PostMapping("/sandbox-confirm")
    @Operation(summary = "Mô phỏng xác nhận thanh toán PayOS thành công ở chế độ Sandbox nội bộ")
    public ResponseEntity<ApiResponse<BookingStatusResponseDTO>> confirmSandbox(
        @RequestParam(value = "bookingCode", required = false) String bookingCode,
        @RequestParam(value = "orderCode", required = false) Long orderCode,
        @RequestParam(value = "bookingCodes", required = false) List<String> bookingCodes
    ) {
        BookingStatusResponseDTO dto = paymentService.confirmSandboxPayment(bookingCode, orderCode, bookingCodes);
        return ResponseEntity.ok(ApiResponse.ok("Đã xác nhận giao dịch thanh toán PayOS Sandbox", dto));
    }

    @PostMapping("/release-lock")
    @Operation(summary = "Giải phóng khóa phòng 15 phút khi khách quay lại bước thông tin để tham khảo thêm")
    public ResponseEntity<ApiResponse<Void>> releaseLock(
        @RequestParam(value = "bookingCode", required = false) String bookingCode,
        @RequestParam(value = "bookingCodes", required = false) List<String> bookingCodes,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        paymentService.releasePaymentLockToStep1(bookingCode, bookingCodes, accountId);
        return ResponseEntity.ok(ApiResponse.ok("Đã mở lại trạng thái tham khảo cho phòng của bạn", null));
    }
}
