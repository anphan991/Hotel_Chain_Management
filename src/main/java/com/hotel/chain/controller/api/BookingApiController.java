package com.hotel.chain.controller.api;

import com.hotel.chain.dto.common.ApiResponse;
import com.hotel.chain.dto.request.BookingHoldRequest;
import com.hotel.chain.dto.request.OnlineBookingCreateRequest;
import com.hotel.chain.dto.response.BookingHoldResponseDTO;
import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.dto.response.SessionBookingsSummaryDTO;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.OnlineBookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Online Booking", description = "API giữ phòng tạm thời 15 phút, gộp đơn và tạo đơn đặt phòng trực tuyến (UC09 / BK01)")
public class BookingApiController {

    private final OnlineBookingService onlineBookingService;

    public BookingApiController(OnlineBookingService onlineBookingService) {
        this.onlineBookingService = onlineBookingService;
    }

    @PostMapping("/hold")
    @Operation(summary = "Giữ tạm thời phòng trống trong 15 phút trước khi thanh toán cọc")
    public ResponseEntity<ApiResponse<BookingHoldResponseDTO>> holdRooms(
        @Valid @RequestBody BookingHoldRequest request,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        BookingHoldResponseDTO holdDto = onlineBookingService.holdRooms(request, accountId);
        return ResponseEntity.ok(ApiResponse.ok("Đã giữ phòng tạm thời trong 15 phút", holdDto));
    }

    @GetMapping("/hold/{holdSessionId}")
    @Operation(summary = "Kiểm tra trạng thái và thời gian đếm ngược của phiên giữ phòng")
    public ResponseEntity<ApiResponse<BookingHoldResponseDTO>> getActiveHold(
        @PathVariable("holdSessionId") String holdSessionId
    ) {
        BookingHoldResponseDTO holdDto = onlineBookingService.getActiveHold(holdSessionId);
        return ResponseEntity.ok(ApiResponse.ok("Phiên giữ phòng đang còn hiệu lực", holdDto));
    }

    @PostMapping("/create")
    @Operation(summary = "Tạo đơn đặt phòng trực tuyến hoặc gộp thêm phòng vào đơn PENDING hiện có")
    public ResponseEntity<ApiResponse<OnlineBookingResponseDTO>> createBooking(
        @Valid @RequestBody OnlineBookingCreateRequest request,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        OnlineBookingResponseDTO created = onlineBookingService.createOnlineBooking(request, accountId);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Khởi tạo đơn đặt phòng thành công, vui lòng thanh toán tiền cọc 50%", created));
    }

    @GetMapping("/session-items")
    @Operation(summary = "Lấy danh sách các phòng đã đặt đang chờ thanh toán cho giỏ Phòng Đã Đặt")
    public ResponseEntity<ApiResponse<SessionBookingsSummaryDTO>> getSessionItems(
        @RequestParam(value = "codes", required = false) List<String> codes,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        SessionBookingsSummaryDTO summary = onlineBookingService.getSessionBookingsSummary(codes, accountId);
        return ResponseEntity.ok(ApiResponse.ok(summary));
    }

    @DeleteMapping("/{bookingCode}/items/{detailId}")
    @Operation(summary = "Xóa 1 phòng khỏi danh sách chờ thanh toán")
    public ResponseEntity<ApiResponse<SessionBookingsSummaryDTO>> removePendingItem(
        @PathVariable("bookingCode") String bookingCode,
        @PathVariable("detailId") Long detailId,
        @RequestParam(value = "codes", required = false) List<String> codes,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        SessionBookingsSummaryDTO summary = onlineBookingService.removePendingBookingItem(
            bookingCode, detailId, codes, accountId
        );
        return ResponseEntity.ok(ApiResponse.ok("Đã bỏ phòng khỏi danh sách chờ thanh toán", summary));
    }
}
