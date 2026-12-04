package com.hotel.chain.controller.api;

import com.hotel.chain.dto.common.ApiResponse;
import com.hotel.chain.dto.request.CancelBookingRequest;
import com.hotel.chain.dto.request.ReviewCreateRequest;
import com.hotel.chain.dto.request.WishlistSyncRequest;
import com.hotel.chain.dto.request.WishlistToggleRequest;
import com.hotel.chain.dto.response.CancelBookingResponseDTO;
import com.hotel.chain.dto.response.OnlineBookingResponseDTO;
import com.hotel.chain.dto.response.ReviewDTO;
import com.hotel.chain.dto.response.WishlistItemDTO;
import com.hotel.chain.dto.response.WishlistToggleResponseDTO;
import com.hotel.chain.entity.enums.BookingStatus;
import com.hotel.chain.security.CustomUserDetails;
import com.hotel.chain.service.OnlineBookingService;
import com.hotel.chain.service.PaymentService;
import com.hotel.chain.service.ReviewService;
import com.hotel.chain.service.WishlistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/customer")
@PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN')")
@Tag(name = "Customer Portal", description = "API cổng khách hàng: lịch sử đơn, hủy đơn 48h, Wishlist và đánh giá sau lưu trú (CUST01 - CUST04)")
public class CustomerPortalApiController {

    private final OnlineBookingService onlineBookingService;
    private final PaymentService paymentService;
    private final WishlistService wishlistService;
    private final ReviewService reviewService;

    public CustomerPortalApiController(
        OnlineBookingService onlineBookingService,
        PaymentService paymentService,
        WishlistService wishlistService,
        ReviewService reviewService
    ) {
        this.onlineBookingService = onlineBookingService;
        this.paymentService = paymentService;
        this.wishlistService = wishlistService;
        this.reviewService = reviewService;
    }

    @GetMapping("/bookings")
    @Operation(summary = "Lấy lịch sử đặt phòng phân trang của hội viên (CUST01 / UC11)")
    public ResponseEntity<ApiResponse<Page<OnlineBookingResponseDTO>>> getMyBookings(
        @RequestParam(value = "status", required = false, defaultValue = "ALL") String status,
        @RequestParam(value = "page", defaultValue = "0") int page,
        @RequestParam(value = "size", defaultValue = "10") int size,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        String normalized = StringUtils.hasText(status) ? status.trim().toUpperCase(Locale.ROOT) : "ALL";
        List<OnlineBookingResponseDTO> all = onlineBookingService.getCustomerBookings(userDetails.getAccountId());
        List<OnlineBookingResponseDTO> filtered = all.stream()
            .filter(b -> matchesBookingStatusFilter(b, normalized))
            .toList();

        int p = Math.max(page, 0);
        int s = size > 0 ? Math.min(size, 50) : 10;
        Pageable pageable = PageRequest.of(p, s);
        int start = (int) pageable.getOffset();
        Page<OnlineBookingResponseDTO> resultPage = start >= filtered.size()
            ? new PageImpl<>(Collections.emptyList(), pageable, filtered.size())
            : new PageImpl<>(filtered.subList(start, Math.min(start + pageable.getPageSize(), filtered.size())), pageable, filtered.size());

        return ResponseEntity.ok(ApiResponse.ok("Tải lịch sử đặt phòng thành công", resultPage));
    }

    @PostMapping("/bookings/{id}/cancel")
    @Operation(summary = "Khách hàng hủy đơn đặt phòng theo quy định hoàn cọc trước 48 giờ (CUST02 / UC12)")
    public ResponseEntity<ApiResponse<CancelBookingResponseDTO>> cancelBookingById(
        @PathVariable("id") Long bookingId,
        @RequestBody(required = false) CancelBookingRequest request,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        OnlineBookingResponseDTO owned = onlineBookingService.getCustomerBookingDetail(bookingId, userDetails.getAccountId());
        CancelBookingResponseDTO cancelled = paymentService.cancelBookingByCustomer(
            owned.getBookingCode(), request, userDetails.getAccountId()
        );
        return ResponseEntity.ok(ApiResponse.ok(cancelled.getMessage(), cancelled));
    }

    @GetMapping("/wishlist")
    @Operation(summary = "Xem danh sách hạng phòng yêu thích của khách hàng (CUST03 / UC16)")
    public ResponseEntity<ApiResponse<List<WishlistItemDTO>>> getWishlist(
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        List<WishlistItemDTO> items = wishlistService.getWishlistItems(userDetails.getAccountId());
        return ResponseEntity.ok(ApiResponse.ok("Tải danh sách phòng yêu thích thành công", items));
    }

    @PostMapping("/wishlist/toggle")
    @Operation(summary = "Thêm hoặc bỏ lưu hạng phòng yêu thích qua AJAX (CUST03 / UC16)")
    public ResponseEntity<ApiResponse<WishlistToggleResponseDTO>> toggleWishlist(
        @Valid @RequestBody WishlistToggleRequest request,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        WishlistToggleResponseDTO dto = wishlistService.toggleWishlist(
            request.getRoomTypeId(), userDetails.getAccountId()
        );
        return ResponseEntity.ok(ApiResponse.ok(dto.getMessage(), dto));
    }

    @PostMapping("/wishlist/sync")
    @Operation(summary = "Đồng bộ danh sách phòng yêu thích từ trình duyệt sau khi đăng nhập (CUST03 / UC16)")
    public ResponseEntity<ApiResponse<List<WishlistItemDTO>>> syncWishlist(
        @Valid @RequestBody WishlistSyncRequest request,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        List<WishlistItemDTO> synced = wishlistService.syncWishlist(
            request.getRoomTypeIds(), userDetails.getAccountId()
        );
        return ResponseEntity.ok(ApiResponse.ok("Đồng bộ danh sách phòng yêu thích thành công", synced));
    }

    @PostMapping(value = "/bookings/{id}/review", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Gửi đánh giá sau lưu trú qua JSON API (CUST04 / UC15)")
    public ResponseEntity<ApiResponse<ReviewDTO>> submitReviewJson(
        @PathVariable("id") Long bookingId,
        @Valid @RequestBody ReviewCreateRequest request,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        ReviewDTO created = reviewService.submitReviewFromApi(bookingId, request, userDetails.getAccountId());
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Gửi đánh giá thành công", created));
    }

    @PostMapping(value = "/bookings/{id}/review", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Gửi đánh giá kèm tối đa 3 ảnh tải lên Cloudinary (CUST04 / UC15, UC30)")
    public ResponseEntity<ApiResponse<ReviewDTO>> submitReviewMultipart(
        @PathVariable("id") Long bookingId,
        @RequestParam("ratingStars") Integer ratingStars,
        @RequestParam("commentText") String commentText,
        @RequestParam(value = "images", required = false) List<MultipartFile> images,
        @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        ReviewDTO created = reviewService.submitReviewFromForm(
            bookingId, ratingStars, commentText, images, userDetails.getAccountId()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.ok("Gửi đánh giá thành công", created));
    }

    public static boolean matchesBookingStatusFilter(OnlineBookingResponseDTO dto, String filter) {
        if (!StringUtils.hasText(filter) || "ALL".equalsIgnoreCase(filter)) {
            return true;
        }
        BookingStatus status = dto.getStatus();
        if (status == null) {
            return false;
        }
        if ("UPCOMING".equalsIgnoreCase(filter)) {
            return status == BookingStatus.CONFIRMED || status == BookingStatus.PENDING;
        }
        return filter.equalsIgnoreCase(status.name());
    }
}
