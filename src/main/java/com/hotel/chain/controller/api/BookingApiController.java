package com.hotel.chain.controller.api;

import com.hotel.chain.dto.common.ApiResponse;
import com.hotel.chain.dto.request.BookingHoldRequest;
import com.hotel.chain.dto.request.CancelBookingRequest;
import com.hotel.chain.dto.request.MembershipQuoteRequest;
import com.hotel.chain.dto.request.OnlineBookingCreateRequest;
import com.hotel.chain.dto.response.BookingHoldResponseDTO;
import com.hotel.chain.dto.response.BookingPricingQuoteDTO;
import com.hotel.chain.dto.response.BookingStatusResponseDTO;
import com.hotel.chain.dto.response.CancelBookingResponseDTO;
import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.dto.response.SessionBookingsSummaryDTO;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.security.GuestBookingAccessService;
import com.hotel.chain.service.MembershipService;
import com.hotel.chain.service.OnlineBookingService;
import com.hotel.chain.service.PaymentService;
import com.hotel.chain.service.RoomSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Online Booking", description = "API giữ phòng tạm thời 15 phút, báo giá phân tầng VIP, gộp đơn và tạo đơn đặt phòng trực tuyến (UC09 / BK01)")
public class BookingApiController {

    private final OnlineBookingService onlineBookingService;
    private final MembershipService membershipService;
    private final RoomSearchService roomSearchService;
    private final PaymentService paymentService;
    private final GuestBookingAccessService guestBookingAccessService;

    public BookingApiController(
        OnlineBookingService onlineBookingService,
        MembershipService membershipService,
        RoomSearchService roomSearchService,
        PaymentService paymentService,
        GuestBookingAccessService guestBookingAccessService
    ) {
        this.onlineBookingService = onlineBookingService;
        this.membershipService = membershipService;
        this.roomSearchService = roomSearchService;
        this.paymentService = paymentService;
        this.guestBookingAccessService = guestBookingAccessService;
    }

    @PostMapping("/quote")
    @Operation(summary = "Tính toán giá phòng, ưu đãi theo hạng thành viên, chính sách mùa vụ, quy đổi điểm và dịch vụ bổ sung")
    public ResponseEntity<ApiResponse<BookingPricingQuoteDTO>> calculatePricingQuote(
        @Valid @RequestBody MembershipQuoteRequest request,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        roomSearchService.validateDateRange(request.getCheckInDate(), request.getCheckOutDate());
        BookingPricingQuoteDTO quote = onlineBookingService.calculateBookingQuote(request, accountId);
        return ResponseEntity.ok(ApiResponse.ok(quote));
    }

    @PostMapping("/hold")
    @Operation(summary = "Giữ tạm thời phòng trống trong 15 phút trước khi thanh toán cọc")
    public ResponseEntity<ApiResponse<BookingHoldResponseDTO>> holdRooms(
        @Valid @RequestBody BookingHoldRequest request,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        HttpServletRequest httpRequest,
        HttpServletResponse httpResponse
    ) {
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        BookingHoldResponseDTO holdDto = onlineBookingService.holdRooms(request, accountId);
        if (accountId == null && holdDto != null) {
            guestBookingAccessService.grantHoldAccess(httpRequest, httpResponse, holdDto.getHoldSessionId());
        }
        return ResponseEntity.ok(ApiResponse.ok("Đã giữ phòng tạm thời trong 15 phút", holdDto));
    }

    @GetMapping("/hold/{holdSessionId}")
    @Operation(summary = "Kiểm tra trạng thái và thời gian đếm ngược của phiên giữ phòng")
    public ResponseEntity<ApiResponse<BookingHoldResponseDTO>> getActiveHold(
        @PathVariable("holdSessionId") String holdSessionId,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        HttpServletRequest httpRequest
    ) {
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        Set<String> allowedGuestHolds = guestBookingAccessService.getAllowedHoldIds(httpRequest);
        BookingHoldResponseDTO holdDto = onlineBookingService.getActiveHold(holdSessionId, accountId, allowedGuestHolds);
        return ResponseEntity.ok(ApiResponse.ok("Phiên giữ phòng đang còn hiệu lực", holdDto));
    }

    @PostMapping("/create")
    @Operation(summary = "Tạo đơn đặt phòng trực tuyến hoặc gộp thêm phòng vào đơn PENDING hiện có")
    public ResponseEntity<ApiResponse<OnlineBookingResponseDTO>> createBooking(
        @Valid @RequestBody OnlineBookingCreateRequest request,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        HttpServletRequest httpRequest,
        HttpServletResponse httpResponse
    ) {
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        Set<String> allowedGuestHolds = guestBookingAccessService.getAllowedHoldIds(httpRequest);
        Set<String> allowedGuestBookings = guestBookingAccessService.getAllowedBookingCodes(httpRequest);
        OnlineBookingResponseDTO created = onlineBookingService.createOnlineBooking(
            request, accountId, allowedGuestHolds, allowedGuestBookings
        );
        if (accountId == null && created != null) {
            guestBookingAccessService.grantBookingAccess(httpRequest, httpResponse, created.getBookingCode());
        }
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Đã lưu lựa chọn vào lịch trình, vui lòng tiếp tục xác nhận dịch vụ", created));
    }

    @GetMapping("/session-items")
    @Operation(summary = "Lấy danh sách các phòng trong lịch trình chờ xác nhận")
    public ResponseEntity<ApiResponse<SessionBookingsSummaryDTO>> getSessionItems(
        @RequestParam(value = "codes", required = false) List<String> codes,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        HttpServletRequest httpRequest
    ) {
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        Set<String> allowedGuestBookings = guestBookingAccessService.getAllowedBookingCodes(httpRequest);
        SessionBookingsSummaryDTO summary = onlineBookingService.getSessionBookingsSummary(
            codes, accountId, allowedGuestBookings
        );
        return ResponseEntity.ok(ApiResponse.ok(summary));
    }

    @DeleteMapping("/{bookingCode}/items/{detailId}")
    @Operation(summary = "Xóa 1 phòng khỏi lịch trình chờ xác nhận")
    public ResponseEntity<ApiResponse<SessionBookingsSummaryDTO>> removePendingItem(
        @PathVariable("bookingCode") String bookingCode,
        @PathVariable("detailId") Long detailId,
        @RequestParam(value = "codes", required = false) List<String> codes,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        HttpServletRequest httpRequest
    ) {
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        Set<String> allowedGuestBookings = guestBookingAccessService.getAllowedBookingCodes(httpRequest);
        SessionBookingsSummaryDTO summary = onlineBookingService.removePendingBookingItem(
            bookingCode, detailId, codes, accountId, allowedGuestBookings
        );
        return ResponseEntity.ok(ApiResponse.ok("Đã cập nhật lịch trình đặt phòng", summary));
    }

    @GetMapping("/lookup")
    @Operation(summary = "Tra cứu đơn đặt phòng bằng mã đơn và số điện thoại liên hệ")
    public ResponseEntity<ApiResponse<OnlineBookingResponseDTO>> lookupBooking(
        @RequestParam("bookingCode") String bookingCode,
        @RequestParam("phone") String phone
    ) {
        OnlineBookingResponseDTO dto = onlineBookingService.lookupBookingByCodeAndPhone(bookingCode, phone);
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }

    @PostMapping("/{bookingCode}/cancel")
    @Operation(summary = "Khách hàng chủ động hủy đơn đặt phòng theo chính sách 48 giờ (UC14)")
    public ResponseEntity<ApiResponse<CancelBookingResponseDTO>> cancelBookingByCustomer(
        @PathVariable("bookingCode") String bookingCode,
        @RequestBody(required = false) CancelBookingRequest request,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        CancelBookingResponseDTO dto = paymentService.cancelBookingByCustomer(bookingCode, request, accountId);
        return ResponseEntity.ok(ApiResponse.ok(dto.getMessage(), dto));
    }

    @GetMapping("/{bookingCode}/status")
    @Operation(summary = "Kiểm tra trạng thái thanh toán và xác nhận đơn đặt phòng")
    public ResponseEntity<ApiResponse<BookingStatusResponseDTO>> getBookingStatus(
        @PathVariable("bookingCode") String bookingCode,
        @RequestParam(value = "orderCode", required = false) Long orderCode,
        @RequestParam(value = "bookingCodes", required = false) List<String> bookingCodes,
        @AuthenticationPrincipal CustomUserDetails userDetails,
        HttpServletRequest httpRequest
    ) {
        Long accountId = userDetails != null ? userDetails.getAccountId() : null;
        Set<String> allowedGuestBookings = guestBookingAccessService.getAllowedBookingCodes(httpRequest);
        BookingStatusResponseDTO dto = paymentService.checkAndSyncPaymentStatus(
            bookingCode, orderCode, bookingCodes, accountId, false, allowedGuestBookings
        );
        return ResponseEntity.ok(ApiResponse.ok(dto));
    }
}
